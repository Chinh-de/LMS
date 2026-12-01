"""Chạy thử trọn luồng video với api và worker thật. Đọc SEED_PASSWORD từ môi trường."""
import json
import os
import pathlib
import subprocess
import tempfile
import time
import urllib.request

API = 'http://localhost:8080/api/v1'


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


token = call('POST', API + '/auth/login',
             body={'email': 'giangvien@lms.test', 'password': os.environ['SEED_PASSWORD']})['accessToken']
course = call('POST', API + '/courses', token, {'title': 'Smoke video'})['id']
with tempfile.TemporaryDirectory() as folder:
    video = pathlib.Path(folder, 'clip.mp4')
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-f', 'lavfi', '-i', 'testsrc2=size=1920x1080:rate=30',
                    '-f', 'lavfi', '-i', 'sine', '-t', '20', '-c:v', 'libx264', '-preset', 'ultrafast',
                    '-pix_fmt', 'yuv420p', '-c:a', 'aac', str(video)], check=True)
    content = video.read_bytes()
ticket = call('POST', f'{API}/courses/{course}/media', token,
              {'fileName': 'clip.mp4', 'contentType': 'video/mp4', 'size': len(content)})
call('PUT', ticket['uploadUrl'], raw=content, content_type='video/mp4')
asset = ticket['assetId']
print('sau xac nhan:', call('POST', f'{API}/media/{asset}/complete', token)['status'])
started = time.time()
status = 'PROCESSING'
while status == 'PROCESSING' and time.time() - started < 240:
    time.sleep(2)
    status = call('GET', f'{API}/media/{asset}', token)['status']
print(f'ket qua: {status} sau {time.time() - started:.0f}s, file {len(content) // 1024} KB, asset {asset}')
