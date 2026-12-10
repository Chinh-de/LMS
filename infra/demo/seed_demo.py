"""Tạo một khóa demo qua API thật. Cần: hệ thống đang chạy với profile dev, ffmpeg, biến SEED_PASSWORD."""
import datetime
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


def login(email):
    return call('POST', API + '/auth/login',
                body={'email': email, 'password': os.environ['SEED_PASSWORD']})['accessToken']


teacher = login('giangvien@lms.test')
student = login('hocvien@lms.test')

course = call('POST', API + '/courses', teacher, {'title': 'Kiến trúc phần mềm (demo)'})['id']
base = f'{API}/courses/{course}'
section = call('POST', base + '/sections', teacher, {'title': 'Chương 1: Nhập môn'})['id']


def lesson(title, kind, data):
    return call('POST', f'{base}/sections/{section}/lessons', teacher,
                {'title': title, 'type': kind, 'data': data})['id']


article = lesson('Kiến trúc phần mềm là gì', 'ARTICLE',
                 {'markdown': '# Kiến trúc\nCác quyết định khó thay đổi.'})

with tempfile.TemporaryDirectory() as folder:
    clip = pathlib.Path(folder, 'clip.mp4')
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-f', 'lavfi', '-i', 'testsrc2=size=1280x720:rate=30',
                    '-f', 'lavfi', '-i', 'sine', '-t', '20', '-c:v', 'libx264', '-preset', 'ultrafast',
                    '-pix_fmt', 'yuv420p', '-c:a', 'aac', str(clip)], check=True)
    content = clip.read_bytes()
ticket = call('POST', base + '/media', teacher,
              {'fileName': 'clip.mp4', 'contentType': 'video/mp4', 'size': len(content)})
call('PUT', ticket['uploadUrl'], raw=content, content_type='video/mp4')
asset = ticket['assetId']
call('POST', f'{API}/media/{asset}/complete', teacher)
status, started = 'PROCESSING', time.time()
while status == 'PROCESSING' and time.time() - started < 240:
    time.sleep(2)
    status = call('GET', f'{API}/media/{asset}', teacher)['status']
print(f'video: {status} sau {time.time() - started:.0f}s')
video = lesson('Video: các lớp kiến trúc', 'VIDEO', {'source': 'UPLOAD', 'assetId': asset})

for text, options in [('Port nằm ở tầng nào?', ['Application', 'Giao diện']),
                      ('Adapter dùng để làm gì?', ['Chuyển đổi interface', 'Lưu cache'])]:
    call('POST', base + '/questions', teacher, {
        'topic': 'Nhập môn', 'difficulty': 'EASY', 'type': 'SINGLE_CHOICE', 'text': text,
        'options': [{'text': option, 'correct': i == 0} for i, option in enumerate(options)]})
quiz = call('POST', base + '/quizzes', teacher, {
    'title': 'Kiểm tra chương 1', 'matrix': [{'topic': 'Nhập môn', 'difficulty': 'EASY', 'count': 2}],
    'durationMinutes': 10, 'maxAttempts': 3, 'passPercent': 50,
    'scoringMode': 'ALL_OR_NOTHING', 'gradePolicy': 'HIGHEST'})['id']
quiz_lesson = lesson('Kiểm tra chương 1', 'QUIZ', {'quizId': quiz})

call('POST', base + '/publish', teacher)
enrollment = call('POST', base + '/enrollments', student)['id']
due = (datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=7)).strftime('%Y-%m-%dT%H:%M:%SZ')
assignment = call('POST', base + '/assignments', teacher, {
    'title': 'Tiểu luận: chọn kiến trúc', 'instructions': 'Viết 200 từ.', 'maxScore': 10, 'dueAt': due})['id']
call('POST', f'{base}/lessons/{article}/questions-and-answers', student, {'body': 'Port khác adapter thế nào?'})

# Khóa trả phí riêng và một mã giảm giá cho kịch bản mua khóa (cổng giả lập của profile dev). Không đặt giá lên
# khóa mẫu ở trên để các bước đăng ký miễn phí chạy lại được.
paid = call('POST', API + '/courses', teacher, {'title': 'Thiết kế hệ thống nâng cao (trả phí)'})['id']
paid_base = f'{API}/courses/{paid}'
paid_section = call('POST', paid_base + '/sections', teacher, {'title': 'Chương 1'})['id']
call('POST', f'{paid_base}/sections/{paid_section}/lessons', teacher,
     {'title': 'Bài mở đầu', 'type': 'ARTICLE', 'data': {'markdown': '# Nội dung trả phí'}})
call('POST', paid_base + '/publish', teacher)
call('PUT', paid_base + '/price', teacher, {'amountVnd': 199000})
now = datetime.datetime.now(datetime.timezone.utc)
stamp = '%Y-%m-%dT%H:%M:%SZ'
# Mã khác nhau mỗi lần chạy để chạy lại seed không đụng coupon_code_taken
coupon_code = 'DEMO' + now.strftime('%d%H%M%S')
call('POST', API + '/coupons', login('admin@lms.test'), {
    'code': coupon_code, 'type': 'AMOUNT', 'value': 50000,
    'startsAt': (now - datetime.timedelta(days=1)).strftime(stamp),
    'endsAt': (now + datetime.timedelta(days=90)).strftime(stamp)})

ids = {'course': course, 'article': article, 'video': video, 'videoAsset': asset, 'quiz': quiz,
       'quizLesson': quiz_lesson, 'enrollment': enrollment, 'assignment': assignment,
       'paidCourse': paid, 'couponCode': coupon_code}
print(json.dumps(ids, indent=2))

variables = ''.join(f'@{name} = {value}\n' for name, value in ids.items())
template = pathlib.Path(__file__).with_name('demo.template.http').read_text(encoding='utf-8')
pathlib.Path(__file__).with_name('demo.http').write_text(variables + template, encoding='utf-8')
