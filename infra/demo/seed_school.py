"""Dữ liệu mẫu kiểu trường phổ thông: lớp 1 đến 12, các môn quen thuộc. Học sinh và số liệu đều là giả.

Video là bài giảng công khai trên YouTube (videos.json), ảnh bìa lấy từ Wikimedia Commons (covers/NGUON.md).
Chạy trên CSDL dev mới, profile dev, cần SEED_PASSWORD và DB_USER.
Đi qua API thật; riêng ngày đăng ký được rải lại bằng SQL vì API không cho đặt ngày trong quá khứ.
"""
import datetime
import json
import os
import pathlib
import random
import subprocess
import urllib.request

API = 'http://127.0.0.1:8080/api/v1'  # localhost trên Windows chậm 2 giây mỗi yêu cầu
PASSWORD = os.environ['SEED_PASSWORD']
HERE = pathlib.Path(__file__).parent
VIDEOS = json.loads((HERE / 'videos.json').read_text(encoding='utf-8'))
random.seed(12)


def call(method, url, token=None, body=None, raw=None, content_type='application/json'):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    request = urllib.request.Request(url if url.startswith('http') else API + url, data=data, method=method)
    if data is not None:
        request.add_header('Content-Type', content_type)
    if token:
        request.add_header('Authorization', 'Bearer ' + token)
    with urllib.request.urlopen(request, timeout=60) as response:
        payload = response.read()
        return json.loads(payload) if payload and 'json' in response.headers.get('Content-Type', '') else None


def login(email):
    return call('POST', '/auth/login', body={'email': email, 'password': PASSWORD})['accessToken']


# (lớp, môn, ảnh bìa, mô tả, [(câu hỏi, đáp án đúng, đáp án sai)])
COURSES = [
    (1, 'Tiếng Việt', 'tv', 'Làm quen chữ cái, ghép vần và đọc trơn.',
     [('Chữ nào đứng đầu bảng chữ cái?', 'a', 'b'), ('Tiếng "bà" có dấu gì?', 'Dấu huyền', 'Dấu sắc'), ('"b" ghép "a" được?', 'ba', 'ab')]),
    (1, 'Toán', 'toan', 'Các số đến 10, so sánh và phép cộng đầu tiên.',
     [('2 + 3 bằng?', '5', '6'), ('Số liền sau của 7 là?', '8', '6'), ('Số nào lớn hơn?', '9', '4')]),
    (2, 'Toán', 'toan', 'Cộng trừ có nhớ trong phạm vi 100.',
     [('28 + 5 bằng?', '33', '32'), ('40 - 7 bằng?', '33', '47'), ('1 giờ bằng bao nhiêu phút?', '60', '100')]),
    (3, 'Tiếng Anh', 'anh', 'Chào hỏi, giới thiệu bản thân và từ vựng quen thuộc.',
     [('"Hello" nghĩa là?', 'Xin chào', 'Tạm biệt'), ('"My name is..." dùng để?', 'Giới thiệu tên', 'Hỏi giờ'), ('"Book" là?', 'Quyển sách', 'Cái bàn')]),
    (4, 'Toán', 'toan', 'Số tự nhiên đến lớp triệu, bốn phép tính.',
     [('25 x 4 bằng?', '100', '90'), ('Số 100 000 có mấy chữ số 0?', '5', '4'), ('84 : 4 bằng?', '21', '24')]),
    (5, 'Tiếng Việt', 'tv', 'Đọc hiểu, từ đồng nghĩa và viết đoạn văn.',
     [('Từ đồng nghĩa với "to" là?', 'lớn', 'nhỏ'), ('Câu hỏi kết thúc bằng?', 'Dấu chấm hỏi', 'Dấu phẩy'), ('"Chăm chỉ" trái nghĩa với?', 'lười biếng', 'siêng năng')]),
    (6, 'Toán', 'toan', 'Tập hợp, số tự nhiên và số nguyên.',
     [('Tập hợp thường được kí hiệu bằng?', 'Chữ cái in hoa', 'Chữ số'), ('(-3) + 5 bằng?', '2', '-8'), ('Số nguyên tố nhỏ nhất là?', '2', '1')]),
    (6, 'Ngữ văn', 'van', 'Truyện, thơ và cách viết bài văn kể chuyện.',
     [('Người kể xưng "tôi" là ngôi thứ mấy?', 'Thứ nhất', 'Thứ ba'), ('Thơ lục bát có cặp câu?', '6 và 8 tiếng', '5 và 7 tiếng'), ('Từ láy là?', 'long lanh', 'bàn ghế')]),
    (7, 'Tiếng Anh', 'anh', 'Sở thích, lối sống lành mạnh và cộng đồng.',
     [('"Hobby" nghĩa là?', 'Sở thích', 'Bài tập'), ('She ___ music.', 'likes', 'like'), ('"Healthy" là?', 'Lành mạnh', 'Mệt mỏi')]),
    (7, 'Lịch sử', 'su', 'Tây Âu thời phong kiến và các cuộc phát kiến địa lí.',
     [('Người tìm ra châu Mĩ năm 1492?', 'C. Cô-lôm-bô', 'Ma-gien-lăng'), ('Lãnh địa là đơn vị của chế độ?', 'Phong kiến', 'Nguyên thủy'), ('Đoàn thám hiểm đi vòng quanh Trái Đất do ai khởi đầu?', 'Ma-gien-lăng', 'Đi-a-xơ')]),
    (8, 'Hóa học', 'hoa', 'Phản ứng hóa học, mol và nồng độ dung dịch.',
     [('Chất ban đầu của phản ứng gọi là?', 'Chất tham gia', 'Sản phẩm'), ('Kí hiệu của oxygen là?', 'O', 'Ox'), ('Khối lượng trong phản ứng hóa học?', 'Được bảo toàn', 'Giảm đi')]),
    (8, 'Vật lí', 'ly', 'Khối lượng riêng, áp suất và lực đẩy Archimedes.',
     [('Công thức khối lượng riêng?', 'D = m / V', 'D = m x V'), ('Đơn vị áp suất?', 'Pa', 'N'), ('Lực đẩy Archimedes hướng?', 'Lên trên', 'Xuống dưới')]),
    (9, 'Toán', 'toan', 'Căn bậc hai, phương trình và hệ phương trình, ôn thi vào 10.',
     [('Căn bậc hai số học của 49?', '7', '-7'), ('Nghiệm của 2x - 6 = 0?', '3', '-3'), ('Điều kiện xác định của √x?', 'x ≥ 0', 'x < 0')]),
    (9, 'Ngữ văn', 'van', 'Đọc hiểu văn bản và nghị luận ôn thi vào 10.',
     [('Tác giả "Truyện Kiều"?', 'Nguyễn Du', 'Nguyễn Trãi'), ('Văn nghị luận cần?', 'Luận điểm và dẫn chứng', 'Chỉ cảm xúc'), ('"Mặt trời của mẹ" là phép?', 'Ẩn dụ', 'Nói quá')]),
    (10, 'Vật lí', 'ly', 'Động học, động lực học và an toàn thí nghiệm.',
     [('Đơn vị SI của lực?', 'N', 'J'), ('Gia tốc rơi tự do xấp xỉ?', '9,8 m/s²', '8,9 m/s²'), ('Vận tốc là đại lượng?', 'Vectơ', 'Vô hướng')]),
    (10, 'Tin học', 'tin', 'Lập trình Python từ câu lệnh đầu tiên.',
     [('Lệnh in ra màn hình?', 'print()', 'echo()'), ('Phép gán dùng kí hiệu?', '=', '=='), ('Kiểu của 3.5 là?', 'float', 'int')]),
    (11, 'Hóa học', 'hoa', 'Cân bằng hóa học, nitrogen và đại cương hữu cơ.',
     [('pH của nước nguyên chất ở 25°C?', '7', '0'), ('Dung dịch acid có pH?', 'Nhỏ hơn 7', 'Lớn hơn 7'), ('Khí chiếm nhiều nhất trong không khí?', 'N2', 'O2')]),
    (11, 'Sinh học', 'sinh', 'Trao đổi chất, quang hợp và hô hấp ở sinh vật.',
     [('Quang hợp giải phóng khí?', 'O2', 'CO2'), ('Bào quan thực hiện quang hợp?', 'Lục lạp', 'Ti thể'), ('Cây hút nước chủ yếu qua?', 'Lông hút', 'Lá')]),
    (12, 'Toán', 'toan', 'Đạo hàm, khảo sát hàm số và ôn thi tốt nghiệp.',
     [('Đạo hàm của x²?', '2x', 'x'), ("f'(x) > 0 trên khoảng thì hàm số?", 'Đồng biến', 'Nghịch biến'), ('Nguyên hàm của 1?', 'x + C', 'C')]),
    (12, 'Địa lí', 'dia', 'Địa lí tự nhiên và kinh tế Việt Nam, ôn thi tốt nghiệp.',
     [('Việt Nam nằm ở khu vực?', 'Đông Nam Á', 'Nam Á'), ('Khí hậu nước ta là?', 'Nhiệt đới ẩm gió mùa', 'Ôn đới'), ('Quần đảo Trường Sa thuộc tỉnh, thành?', 'Khánh Hòa', 'Cà Mau')]),
]

HO = ['Nguyễn', 'Trần', 'Lê', 'Phạm', 'Hoàng', 'Vũ', 'Đặng', 'Bùi', 'Đỗ', 'Ngô']
TEN = ['Minh Anh', 'Quốc Bảo', 'Thu Hà', 'Gia Huy', 'Ngọc Lan', 'Đức Long', 'Thảo My', 'Hải Nam', 'Khánh Linh', 'Tuấn Kiệt',
       'Mai Phương', 'Văn Phúc']

admin = login('admin@lms.test')
teacher = login('giangvien@lms.test')

students = [login('hocvien@lms.test')]
for index in range(1, 41):
    email = f'hs{index:02d}@lms.test'
    call('POST', '/auth/register', body={'email': email, 'displayName': f'{HO[index % len(HO)]} {TEN[index % len(TEN)]}', 'password': PASSWORD})
    students.append(login(email))

grades = {g: call('POST', '/admin/categories', admin, {'name': f'Lớp {g}'})['id'] for g in range(1, 13)}


def upload_cover(base, key):
    image = (HERE / 'covers' / f'{key}.jpg').read_bytes()
    ticket = call('POST', base + '/media', teacher, {'fileName': f'{key}.jpg', 'contentType': 'image/jpeg', 'size': len(image)})
    call('PUT', ticket['uploadUrl'], raw=image, content_type='image/jpeg')
    call('POST', f"/media/{ticket['assetId']}/complete", teacher)
    call('PUT', base + '/cover', teacher, {'assetId': ticket['assetId']})


for number, (grade, subject, cover, summary, questions) in enumerate(COURSES):
    title = f'{subject} lớp {grade}'
    videos = VIDEOS[f'{grade}|{subject}']
    course = call('POST', '/courses', teacher, {'title': title})['id']
    base = f'/courses/{course}'
    channels = ', '.join(sorted({v['channel'] for v in videos}))
    call('PUT', base + '/intro', teacher, {
        'summary': summary,
        'description': f'## Bạn sẽ học\n\n{summary}\n\n- Xem video bài giảng\n- Làm bài kiểm tra tự chấm\n- Nộp bài tập, hỏi đáp theo bài\n\n_Video công khai trên YouTube của: {channels}._'})
    call('PUT', base + '/category', teacher, {'categoryId': grades[grade], 'subject': subject})
    upload_cover(base, cover)

    section = call('POST', base + '/sections', teacher, {'title': 'Chương 1'})['id']

    def lesson(name, kind, data):
        return call('POST', f'{base}/sections/{section}/lessons', teacher, {'title': name[:200], 'type': kind, 'data': data})['id']

    article = lesson('Mục tiêu và cách học', 'ARTICLE', {
        'markdown': f'# {title}\n\n{summary}\n\n1. Xem hết video\n2. Ghi lại **ý chính**\n3. Làm bài kiểm tra cuối chương'})
    watched = [lesson(v['title'], 'VIDEO', {'source': 'YOUTUBE', 'youtubeId': v['youtubeId']}) for v in videos]
    for text, right, wrong in questions:
        call('POST', base + '/questions', teacher, {
            'topic': 'Chương 1', 'difficulty': 'EASY', 'type': 'SINGLE_CHOICE', 'text': text,
            'options': [{'text': right, 'correct': True}, {'text': wrong, 'correct': False}]})
    quiz = call('POST', base + '/quizzes', teacher, {
        'title': 'Kiểm tra chương 1', 'matrix': [{'topic': 'Chương 1', 'difficulty': 'EASY', 'count': len(questions)}],
        'durationMinutes': 15, 'maxAttempts': 3, 'passPercent': 50, 'scoringMode': 'ALL_OR_NOTHING', 'gradePolicy': 'HIGHEST'})['id']
    lesson('Kiểm tra chương 1', 'QUIZ', {'quizId': quiz})
    call('POST', base + '/publish', teacher)
    call('PUT', base + '/members', teacher, {'email': 'trogiang@lms.test', 'role': 'ASSISTANT'})
    due = (datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=3 + number % 9)).strftime('%Y-%m-%dT%H:%M:%SZ')
    assignment = call('POST', base + '/assignments', teacher, {
        'title': f'Bài tập {title}', 'instructions': 'Viết **3 đến 5 câu** tóm tắt điều em học được:\n\n- Ý chính\n- Một ví dụ',
        'maxScore': 10, 'dueAt': due})['id']
    right_answers = {text: right for text, right, _ in questions}

    size = random.randint(4, 15)
    chosen = random.sample(students[1:], size)
    if grade in (6, 9, 10, 12):
        chosen.append(students[0])  # tài khoản học viên mẫu
    for token in chosen:
        enrollment = call('POST', base + '/enrollments', token)['id']
        steps = random.choices([0, 1, 2, 3], weights=[2, 3, 2, 6])[0]
        if steps >= 1:
            call('POST', f'/enrollments/{enrollment}/lessons/{article}/completion', token)
        for video in watched[: max(0, steps - 1)]:
            call('PUT', f'/enrollments/{enrollment}/lessons/{video}/watch', token,
                 {'durationSeconds': 600, 'positionSeconds': 590, 'segments': [{'from': 0, 'to': 590}]})
        if steps == 3 and random.random() < 0.85:
            attempt = call('POST', f'{base}/quizzes/{quiz}/attempts', token)
            skill = random.choice([0.35, 0.6, 0.75, 0.9, 1.0])
            answers = {}
            for question in attempt['questions']:
                options = [o if isinstance(o, str) else o['text'] for o in question['options']]
                good = options.index(right_answers[question['text']])
                answers[question['questionId']] = {'selected': [good if random.random() < skill else 1 - good]}
            call('POST', f"/attempts/{attempt['attemptId']}/submission", token, {'revision': 1, 'answers': answers})
        if steps and random.random() < 0.45:
            call('PUT', f'/assignments/{assignment}/submission', token,
                 {'text': 'Em học được:\n\n- Ý chính của bài\n- Một **ví dụ** trong video', 'files': []})
        if random.random() < 0.12:
            posts = f'{base}/lessons/{article}/questions-and-answers'
            question = call('POST', posts, token, {'body': 'Thầy cô cho em hỏi phần này cần **nhớ gì nhất** ạ?'})['id']
            if random.random() < 0.5:
                call('POST', posts, teacher, {'parentId': question, 'body': 'Em xem lại video và ghi 3 ý chính nhé.'})

    submitted = call('GET', f'/assignments/{assignment}/submissions?size=100', teacher)['items']
    for item in submitted[: len(submitted) // 2]:
        call('PUT', f"/submissions/{item['id']}/grade", teacher, {'score': random.randint(5, 10), 'comment': 'Trình bày **rõ ràng**.'})
    print(title, '- học sinh:', len(chosen), '- bài nộp:', len(submitted), flush=True)

# Rải ngày đăng ký trong 6 tháng, dày dần về gần đây
subprocess.run(['docker', 'exec', 'lms-postgres-1', 'psql', '-U', os.environ.get('DB_USER', 'lms'), '-d', 'lms', '-q',
                '-v', 'ON_ERROR_STOP=1', '-c',
                "select setseed(0.42); update learning.enrollments "
                "set enrolled_at = now() - make_interval(days => floor(power(random(), 1.6) * 165)::int)"],
               check=True, stdout=subprocess.DEVNULL)
print('xong')
