"""Thử tắt worker (docker kill) khi đang chuyển mã, rồi bật lại.

Cần API, worker, postgres đang chạy (profile app). Đọc SEED_PASSWORD, DB_USER từ môi trường.
Lease của việc là 2 giờ (ADR-0007), nên sau khi tắt, kịch bản cho lease hết hạn bằng SQL để mô phỏng thời gian trôi.
"""
import json
import os
import pathlib
import subprocess
import tempfile
import time
import urllib.request

API = 'http://localhost:8080/api/v1'
DB_USER = os.environ.get('DB_USER', 'lms')


def call(method, url, token=None, body=None, raw=None, content_type='application/json'):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    request = urllib.request.Request(url, data=data, method=method)
    if data is not None:
        request.add_header('Content-Type', content_type)
    if token:
        request.add_header('Authorization', 'Bearer ' + token)
    with urllib.request.urlopen(request, timeout=60) as response:
        payload = response.read()
        return json.loads(payload) if payload and 'json' in response.headers.get('Content-Type', '') else None


def sql(statement):
    out = subprocess.run(['docker', 'exec', 'lms-postgres-1', 'psql', '-U', DB_USER, '-d', 'lms', '-At', '-c', statement],
                         capture_output=True, text=True, check=True)
    return out.stdout.strip()


def docker(*args):
    subprocess.run(['docker', *args], check=True, capture_output=True)


token = call('POST', API + '/auth/login',
             body={'email': 'giangvien@lms.test', 'password': os.environ['SEED_PASSWORD']})['accessToken']
course = call('POST', API + '/courses', token, {'title': 'Thu tat worker'})['id']
with tempfile.TemporaryDirectory() as folder:
    video = pathlib.Path(folder, 'clip.mp4')
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-f', 'lavfi', '-i', 'testsrc2=size=1920x1080:rate=30',
                    '-f', 'lavfi', '-i', 'sine', '-t', '90', '-c:v', 'libx264', '-preset', 'ultrafast', '-crf', '30',
                    '-pix_fmt', 'yuv420p', '-c:a', 'aac', str(video)], check=True)
    content = video.read_bytes()
ticket = call('POST', f'{API}/courses/{course}/media', token,
              {'fileName': 'clip.mp4', 'contentType': 'video/mp4', 'size': len(content)})
if ticket['uploadUrl']:
    call('PUT', ticket['uploadUrl'], raw=content, content_type='video/mp4')
else:
    size = ticket['partSize']
    for number, url in enumerate(ticket['partUrls']):
        call('PUT', url, raw=content[number * size:(number + 1) * size], content_type='video/mp4')
asset = ticket['assetId']
call('POST', f'{API}/media/{asset}/complete', token)

for _ in range(60):  # chờ worker nhận việc
    if sql(f"select attempts from media.assets where id = '{asset}'") == '1':
        break
    time.sleep(1)
time.sleep(5)  # để FFmpeg chạy được một lúc
docker('kill', 'lms-worker-1')
status = call('GET', f'{API}/media/{asset}', token)['status']
print('1. worker bị tắt giữa chừng, trạng thái:', status)
assert status == 'PROCESSING', 'việc phải còn dở, không được báo xong'

docker('start', 'lms-worker-1')
time.sleep(15)
print('2. worker bật lại, lease còn hiệu lực nên chưa nhận lại:', call('GET', f'{API}/media/{asset}', token)['status'],
      '| claimed_until còn', sql(f"select round(extract(epoch from claimed_until - now())/60) from media.assets where id = '{asset}'"), 'phút')

sql(f"update media.assets set claimed_until = now() where id = '{asset}'")  # mô phỏng hết lease
started = time.time()
status = 'PROCESSING'
while status == 'PROCESSING' and time.time() - started < 300:
    time.sleep(3)
    status = call('GET', f'{API}/media/{asset}', token)['status']
attempts = sql(f"select attempts from media.assets where id = '{asset}'")
print(f'3. sau khi hết lease: {status} sau {time.time() - started:.0f}s, số lần thử {attempts}')
assert status == 'READY' and attempts == '2'

playback = call('POST', f'{API}/media/{asset}/playback', token)
playlist = urllib.request.urlopen('http://localhost:8080' + playback['playlistUrl'], timeout=30).read().decode()
assert 'v720.m3u8' in playlist and 'v360.m3u8' in playlist
print('4. video xử lý lại đầy đủ, phát được cả hai chất lượng. ĐẠT')
