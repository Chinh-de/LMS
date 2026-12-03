---
name: start-task
description: Bắt đầu một issue GitHub trong dự án LMS - đọc issue, tạo nhánh đúng quy ước từ origin/main, đọc AGENTS.md của module và bản tham chiếu reference-v1, đề xuất cách chia thành các PR nhỏ. Dùng khi người dùng gõ /start-task <số issue> hoặc nói bắt đầu làm issue nào.
---

# /start-task <số issue>

1. **Đọc issue**: `gh issue view <n> --json number,title,body,labels,assignees`. Không có số issue thì hỏi; không có
   tiêu chí chấp nhận thì đề nghị người dùng bổ sung trước khi code.
2. **Không mang việc dở**: `git status --porcelain` phải rỗng. Có thay đổi thì hỏi người dùng (commit vào nhánh cũ
   hay stash), không tự xóa.
3. **Tạo nhánh**: `git fetch origin`, rồi `git switch -c <type>/<n>-<slug> origin/main`.
   `type` theo nhãn: `type:feature`→`feat`, `type:bug`→`fix`, tài liệu→`docs`, còn lại→`chore`. `slug` là 2–5 từ
   tiếng Anh, chữ thường, gạch ngang. PR nối tiếp: tạo từ nhánh PR trước thay vì `origin/main`, và ghi lại điều đó.
   Báo người dùng tên nhánh cũ để quay về nếu cần.
4. **Đọc ngữ cảnh** (chỉ phần cần): `AGENTS.md` của module; contract và event liên quan trong
   `docs/contracts/`; file tham chiếu ghi trong issue (`git show reference-v1:<path>`); endpoint trong
   `infra/demo/lms.postman_collection.json` nếu có REST.
5. **Đề xuất chia PR**: mỗi PR ≤ 400 dòng mã sản phẩm, một module, thứ tự domain + use case → persistence + migration
   → REST → web. Với mỗi PR: tên, file dự kiến, tiêu chí chấp nhận nó đóng, test sẽ viết trước. Ước lượng dòng
   bằng cách nhìn kích thước file tương ứng ở `reference-v1`.
6. **Ghi kế hoạch vào issue**: hỏi người dùng rồi `gh issue comment <n> --body-file -` với danh sách PR.
7. Bắt đầu PR đầu tiên bằng test (skill `tdd` nếu có; với use case mới dùng `/new-usecase`).
