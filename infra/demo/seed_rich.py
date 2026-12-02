"""Dữ liệu mẫu cho dashboard: nhiều khóa, nhiều học viên, tiến độ và điểm khác nhau. Mọi người, mọi số liệu là giả.

Chạy trên CSDL dev mới (sau seed_demo.py nếu cần khóa có video). Cần profile dev, SEED_PASSWORD, DB_USER.
Đi qua API thật; riêng ngày đăng ký được rải lại bằng SQL vì API không cho đặt ngày trong quá khứ.
"""
import datetime
import json
import os
import random
import subprocess
import urllib.request

API = 'http://127.0.0.1:8080/api/v1'  # localhost trên Windows chậm 2 giây mỗi yêu cầu
PASSWORD = os.environ['SEED_PASSWORD']
random.seed(7)


def call(method, path, token=None, body=None):
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(API + path, data=data, method=method)
    if data is not None:
        request.add_header('Content-Type', 'application/json')
    if token:
        request.add_header('Authorization', 'Bearer ' + token)
    with urllib.request.urlopen(request, timeout=60) as response:
        payload = response.read()
        return json.loads(payload) if payload and 'json' in response.headers.get('Content-Type', '') else None


def login(email):
    return call('POST', '/auth/login', body={'email': email, 'password': PASSWORD})['accessToken']


admin = login('admin@lms.test')
teacher = login('giangvien@lms.test')

# (tên, danh mục, mô tả ngắn, bài đọc, câu hỏi: (nội dung, đáp án đúng, đáp án sai), độ đông)
COURSES = [
    ('Lập trình Java căn bản', 'Lập trình', 'Cú pháp, hướng đối tượng và bộ sưu tập qua ví dụ ngắn.',
     ['Biến và kiểu dữ liệu', 'Lớp và đối tượng', 'Giao diện và đa hình', 'Collections'],
     [('Từ khóa nào tạo đối tượng?', 'new', 'make'), ('Giao diện khai báo bằng?', 'interface', 'struct'),
      ('Danh sách giữ thứ tự là?', 'List', 'Set'), ('Kiểu nguyên thủy là?', 'int', 'Integer')], 18),
    ('Cơ sở dữ liệu quan hệ', 'Dữ liệu', 'Mô hình quan hệ, chuẩn hóa, truy vấn SQL và chỉ mục.',
     ['Mô hình quan hệ', 'Truy vấn SQL', 'Chuẩn hóa', 'Chỉ mục'],
     [('Lệnh lấy dữ liệu là?', 'SELECT', 'FETCH'), ('Khóa chính cho phép trùng?', 'Không', 'Có'),
      ('Nối hai bảng dùng?', 'JOIN', 'LINK'), ('Chỉ mục giúp?', 'Tìm nhanh hơn', 'Ghi nhanh hơn')], 14),
    ('Thiết kế giao diện web', 'Thiết kế', 'Bố cục, màu sắc, khả năng tiếp cận và thiết kế đáp ứng.',
     ['Bố cục và lưới', 'Màu và tương phản', 'Khả năng tiếp cận'],
     [('Tương phản chữ thường tối thiểu?', '4.5:1', '2:1'), ('Ảnh nội dung cần?', 'Văn bản thay thế', 'Viền'),
      ('Thiết kế đáp ứng nghĩa là?', 'Hợp nhiều cỡ màn hình', 'Phản hồi nhanh')], 11),
    ('Kiểm thử phần mềm', 'Lập trình', 'Test đơn vị, test tích hợp và phát triển hướng kiểm thử.',
     ['Test đơn vị', 'Test tích hợp', 'TDD'],
     [('TDD bắt đầu bằng?', 'Viết test', 'Viết mã'), ('Test đơn vị nên?', 'Chạy nhanh', 'Cần mạng'),
      ('Mock dùng để?', 'Thay phụ thuộc', 'Tăng tốc build')], 8),
    ('Nhập môn điện toán đám mây', 'Hạ tầng', 'Máy ảo, container và lưu trữ đối tượng.',
     ['Máy ảo và container', 'Lưu trữ đối tượng'],
     [('Docker đóng gói thành?', 'Image', 'Snapshot đĩa'), ('S3 là kiểu lưu trữ?', 'Đối tượng', 'Khối')], 5),
]

NAMES = ['Nguyễn Minh Anh', 'Trần Quốc Bảo', 'Lê Thu Hà', 'Phạm Gia Huy', 'Hoàng Ngọc Lan', 'Vũ Đức Long',
         'Đặng Thảo My', 'Bùi Hải Nam', 'Đỗ Khánh Linh', 'Ngô Tuấn Kiệt', 'Dương Mai Phương', 'Lý Văn Phúc',
         'Mai Thanh Tâm', 'Phan Anh Thư', 'Võ Nhật Quang', 'Trịnh Bích Ngọc', 'Hồ Trung Sơn', 'Cao Yến Nhi',
         'Đinh Công Thành', 'Tạ Hương Giang']

students = [('hocvien@lms.test', login('hocvien@lms.test'))]
for index, name in enumerate(NAMES, 1):
    email = f'sv{index:02d}@lms.test'
    call('POST', '/auth/register', body={'email': email, 'displayName': name, 'password': PASSWORD})
    students.append((email, login(email)))

categories = {c['name']: c['id'] for c in call('GET', '/categories')}
for name in ['Lập trình', 'Dữ liệu', 'Thiết kế', 'Hạ tầng']:
    if name not in categories:
        categories[name] = call('POST', '/admin/categories', admin, {'name': name})['id']

for title, category, summary, articles, questions, size in COURSES:
    course = call('POST', '/courses', teacher, {'title': title})['id']
    base = f'/courses/{course}'
    call('PUT', base + '/intro', teacher, {'summary': summary, 'description': summary + '\n\nDữ liệu mẫu để trình diễn.'})
    call('PUT', base + '/category', teacher, {'categoryId': categories[category]})
    section = call('POST', base + '/sections', teacher, {'title': 'Chương 1'})['id']
    lessons = [call('POST', f'{base}/sections/{section}/lessons', teacher, {
        'title': name, 'type': 'ARTICLE',
        'data': {'markdown': f'# {name}\n{summary}\n\n- Ý chính thứ nhất\n- Ý chính thứ hai'}})['id'] for name in articles]
    for text, right, wrong in questions:
        call('POST', base + '/questions', teacher, {
            'topic': 'Tổng hợp', 'difficulty': 'EASY', 'type': 'SINGLE_CHOICE', 'text': text,
            'options': [{'text': right, 'correct': True}, {'text': wrong, 'correct': False}]})
    quiz = call('POST', base + '/quizzes', teacher, {
        'title': 'Kiểm tra cuối khóa', 'matrix': [{'topic': 'Tổng hợp', 'difficulty': 'EASY', 'count': len(questions)}],
        'durationMinutes': 15, 'maxAttempts': 3, 'passPercent': 50,
        'scoringMode': 'ALL_OR_NOTHING', 'gradePolicy': 'HIGHEST'})['id']
    call('POST', f'{base}/sections/{section}/lessons', teacher,
         {'title': 'Kiểm tra cuối khóa', 'type': 'QUIZ', 'data': {'quizId': quiz}})
    call('POST', base + '/publish', teacher)
    call('PUT', base + '/members', teacher, {'email': 'trogiang@lms.test', 'role': 'ASSISTANT'})
    due = (datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=5)).strftime('%Y-%m-%dT%H:%M:%SZ')
    assignment = call('POST', base + '/assignments', teacher,
                      {'title': f'Bài tập: {articles[0]}', 'instructions': 'Viết một đoạn ngắn.', 'maxScore': 10, 'dueAt': due})['id']
    right_answers = {text: right for text, right, _ in questions}

    for _, token in random.sample(students, size):
        enrollment = call('POST', base + '/enrollments', token)['id']
        reached = random.choices([0, 1, len(lessons) - 1, len(lessons)], weights=[2, 3, 3, 6])[0]
        for lesson in lessons[:reached]:
            call('POST', f'/enrollments/{enrollment}/lessons/{lesson}/completion', token)
        if reached == len(lessons) and random.random() < 0.85:
            attempt = call('POST', f'{base}/quizzes/{quiz}/attempts', token)
            skill = random.choice([0.35, 0.6, 0.75, 0.9, 1.0])
            answers = {}
            for question in attempt['questions']:
                options = [o if isinstance(o, str) else o['text'] for o in question['options']]
                good = options.index(right_answers[question['text']])
                answers[question['questionId']] = {'selected': [good if random.random() < skill else 1 - good]}
            call('POST', f"/attempts/{attempt['attemptId']}/submission", token, {'revision': 1, 'answers': answers})
        if reached and random.random() < 0.5:
            call('PUT', f'/assignments/{assignment}/submission', token, {'text': 'Bài làm mẫu.', 'files': []})
        if random.random() < 0.15:
            call('POST', f'{base}/lessons/{lessons[0]}/questions-and-answers', token,
                 {'body': 'Thầy cô cho em xin thêm ví dụ cho phần này ạ.'})

    submitted = call('GET', f'/assignments/{assignment}/submissions?size=100', teacher)['items']
    for item in submitted[: len(submitted) * 2 // 3]:
        call('PUT', f"/submissions/{item['id']}/grade", teacher,
             {'score': random.randint(5, 10), 'comment': 'Trình bày rõ.'})
    print(title, '- học viên:', size, '- bài nộp:', len(submitted))

# Rải ngày đăng ký trong 6 tháng, dày dần về gần đây
subprocess.run(['docker', 'exec', 'lms-postgres-1', 'psql', '-U', os.environ.get('DB_USER', 'lms'), '-d', 'lms',
                '-v', 'ON_ERROR_STOP=1', '-c',
                "select setseed(0.42); update learning.enrollments "
                "set enrolled_at = now() - make_interval(days => floor(power(random(), 1.6) * 165)::int)"],
               check=True)
print('xong')
