# Hệ thống tự động sinh và xác minh ca Kiểm thử đơn vị (Unit Test) cho Java dựa trên Đặc tả nghiệp vụ bằng ngôn ngữ tự nhiên chống thiên vị AI

Đồ án Chuyên ngành — Khoa Công nghệ Thông tin, Trường Đại học Công nghệ Sài Gòn (STU).

- **Sinh viên thực hiện:** Phạm Trúc Quỳnh (MSSV: `DH52301658` — Lớp `D23_TH04`)
- **Giảng viên hướng dẫn:** Thầy Bùi Nhật Bằng
- **Năm thực hiện:** 2026

---

## 1. Giới thiệu bài toán & Giải pháp

Khi ứng dụng Mô hình Ngôn ngữ lớn (LLM) để sinh Unit Test trực tiếp từ đồng thời đặc tả và mã nguồn, quá trình kiểm thử tự động thường đối mặt với ba rủi ro cốt lõi:

1. **Hiện tượng "AI nịnh bợ" (AI Sycophancy):** AI tự điều chỉnh câu lệnh `assert` cho khớp với mã nguồn đang có lỗi logic để bộ kiểm thử báo vượt qua (Pass).
2. **Báo động giả (False Positive) và Độ phủ "ảo":** Thiếu bước rà soát của con người trên các điều kiện biên phức tạp khiến bộ kiểm thử đánh trượt cả chương trình đúng, hoặc đạt độ phủ dòng (Line Coverage) cao nhưng vẫn bỏ lọt lỗi góc khuất (*corner-case bugs*).
3. **Ảo tưởng phụ thuộc (Dependency Hallucination):** AI tự sinh các thư viện hoặc phương thức không tồn tại trong môi trường biên dịch thực tế.

Hệ thống đề xuất **Quy trình 3 Pha lấy Đặc tả làm trung tâm (Spec-Centric & Anti-Sycophancy Flow)** tích hợp **2 Chốt chặn kiểm duyệt có con người tham gia (Human-in-the-loop)**:

- **Pha 1 & Chốt chặn 1 (Cô lập mã nguồn & AI Highlight):** Backend ẩn hoàn toàn mã nguồn Java, chỉ gửi đặc tả nghiệp vụ sang Gemini API để sinh **Checklist kiểm thử phác thảo** (JSON Schema theo 4 chiến lược: *Luồng chính*, *Ngoại lệ*, *Giá trị biên*, *Tổ hợp điều kiện chéo*) kèm trích dẫn nguyên văn câu quy tắc gốc (`source_context`). Giao diện Web hiển thị đối chiếu song song 2 cột (*Side-by-Side*) tích hợp thuật toán **AI Highlight 4 tầng chuẩn Unicode** (*Hover* xem nhanh và *Click* khóa cố định) giúp người kiểm thử rà soát, cụ thể hóa dữ liệu biên và chốt Checklist.
- **Pha 2 & Chốt chặn 2 (Chuyển hóa 1:1 & Contextual Bounding):** Tự động đánh số từng hạng mục (`Checklist #1`, `Checklist #2`, ...), kết hợp mã nguồn Java gốc với danh sách Checklist đã duyệt để chuyển hóa trực tiếp theo tỷ lệ **1:1** thành các phương thức `@Test` JUnit 5 gắn nhãn `@DisplayName("[Checklist #X] ...")`. Áp dụng kỹ thuật *Contextual Bounding* (chỉ sử dụng JDK 17, JUnit 5, Mockito; cấm sửa lệnh `assert` theo mã nguồn lỗi).
- **Pha 3 (Thực thi cô lập, Bộ lọc 3 nhánh & Đánh giá đa chiều):** Quét bảo mật tĩnh (*Regex Hard-Blocking*), chuẩn hóa tên lớp/đồng bộ `package`, thực thi ngầm `mvn test -B` qua `ProcessBuilder` (timeout 120 giây) kết hợp **JaCoCo Java Agent 0.8.12**. Bộ lọc tự động điều phối 3 nhánh:
  - **Rẽ nhánh A (Lỗi Logic — `AssertionFailedError`):** Bẻ gãy vòng lặp ngay lập tức, cấm AI sửa `assert`, hiển thị khối **Chẩn đoán & Truy vết ngược 3 tầng** (đối sánh *Expected vs. Actual* → chỉ đích danh thẻ `Checklist #STT` ở Pha 1 → cắt đoạn code hàm `@Test` lỗi kèm số dòng ở Pha 2).
  - **Rẽ nhánh B (Lỗi Biên dịch — `COMPILATION ERROR`):** Trích xuất log `[ERROR]` để AI tự sửa cú pháp tối đa 3 lần (giữ nguyên nhãn `@DisplayName`); bóc tách tọa độ file/dòng/cột nếu vẫn lỗi.
  - **Rẽ nhánh C (Test Pass 100%):** Đối chiếu độ phủ dòng C0 với ngưỡng kỳ vọng; nếu chưa đạt, quét `jacoco.xml` lọc danh sách tọa độ dòng/nhánh bị sót (`uncoveredDetails`) để AI sinh bổ sung `@Test` tối đa 3 lần.
  - **Đánh giá đa chiều & Vòng lặp cải tiến (Feedback Loop):** Hiển thị Biểu đồ Cột đôi JaCoCo (C0, C1, Instruction, Method) và Biểu đồ Radar 9 đỉnh từ **AI Trọng tài (LLM-as-a-Judge)** chấm 9 tiêu chí chất lượng; hỗ trợ quay lui Pha 1/Pha 2 bảo toàn phiên và mở khóa sửa mã nguồn Java trực tiếp tại Pha 3.

---

## 2. Cấu trúc Repository

```text
AutoUnitTest-Java-AntiSycophancy/
├── AUTO_UNITTEST_SYSTEM/
│   └── frontend/                 # Giao diện Web 3 Pha (React 19, Vite 8, Chart.js, PrismJS)
├── Unit_Test_Generator/          # Máy chủ RESTful API (Spring Boot 3.3.4, JDK 17, Maven, JaCoCo)
├── trickybugs_exp/               # Hạ tầng tự động hóa thực nghiệm đối chứng trên TrickyBugs (MSR 2024)
│   ├── filter_trickybugs.py      # Script lọc tự động 10 bài toán (RANDOM_SEED = 42, 52 lỗi Java thật)
│   ├── run_luong1_auto.py        # Script chạy Luồng 1 tự động qua 3 REST API Spring Boot
│   ├── eval_problem.py           # Chấm đa lỗi cô lập từng @Test trên tiến trình JVM độc lập
│   ├── summarize_l1_eval.py      # Hợp nhất bảng kết quả chấm 52 lỗi của Luồng 1
│   ├── run_pitest_batch.py       # Tự động hóa kiểm thử đột biến PITest hàng loạt (Luồng 1 vs Luồng 2)
│   ├── selected_trickybugs/      # 10 bài toán chuẩn đã lọc (TB01–TB10: spec, all_buggy, all_fixed)
│   ├── l1_tests/ & l2_tests/     # Bộ mã JUnit 5 đối chứng của Luồng 1 và Luồng 2
│   ├── l1_runs/                  # Dữ liệu lưu vết JSON qua các pha của Luồng 1
│   ├── pitest_reports/           # Báo cáo HTML/XML kiểm thử đột biến PITest của cả 2 luồng
│   └── *.csv                     # Các bảng tổng hợp số liệu định lượng
├── .gitignore
└── README.md
```

> **Lưu ý về dữ liệu gốc:** Kho bài toán thô `problems/` (324 bài toán nén trong `problems.tar.gz`) của bộ dữ liệu **TrickyBugs** không được đẩy lên kho lưu trữ này do dung lượng lớn. Để tải dữ liệu gốc, tham khảo kho chính thức tại [RinCloud/TrickyBugs](https://github.com/RinCloud/TrickyBugs). Toàn bộ 10 bài toán đã sàng lọc (52 cặp lỗi–vá), mã kiểm thử và báo cáo minh chứng đều có sẵn trong `trickybugs_exp/`.

---

## 3. Công nghệ & Môi trường sử dụng

| Thành phần | Công nghệ / Phiên bản | Vai trò |
| :--- | :--- | :--- |
| **Ngôn ngữ & Build** | JDK `17.0.18`, Apache Maven `3.9.16` | Nền tảng vận hành Backend và thực thi ngầm `mvn test -B` |
| **Backend** | Spring Boot `3.3.4`, `jackson-databind` | Máy chủ RESTful API (cổng `8081`), điều phối 3 Pha và bóc tách JSON |
| **Mô hình AI** | Google Gemini API (`gemini-3.5-flash-lite`) | Sinh Checklist JSON, sinh/sửa mã JUnit 5, LLM Judge 9 tiêu chí (`temperature=0.2`, Retry 6 lần) |
| **Đo lường hộp trắng** | JaCoCo Java Agent `0.8.12` | Đo độ phủ dòng (C0), nhánh (C1), lệnh và phương thức qua `jacoco.xml` |
| **Frontend** | React `19.2.8`, Vite `8.2.2`, Chart.js `4.4.8`, PrismJS | Giao diện 3 Pha (cổng `5173`), AI Highlight Side-by-Side, CodeEditor, biểu đồ cột & radar |
| **Kiểm thử đột biến** | PITest `1.15.2` + `pitest-junit5-plugin 1.2.1` | Đo chỉ số *Mutation Score (%)* đối chứng Luồng 1 và Luồng 2 |
| **Tự động hóa thực nghiệm** | Python `3.x` | Lọc benchmark, chạy đối chứng API, đánh giá cô lập từng JVM và chạy PITest hàng loạt |

---

## 4. Hướng dẫn cài đặt và khởi chạy

### Yêu cầu tiên quyết
- Đã cài đặt **JDK 17+**, **Apache Maven 3.9+**, **Node.js 18+** và **Python 3.x** (nếu chạy lại script thực nghiệm).
- Đã thiết lập biến môi trường hệ thống:
  - `JAVA_HOME`, `MAVEN_HOME` (và thêm vào `PATH`).
  - `GEMINI_API_KEY`: khóa Google Gemini API (xác thực qua HTTP Header `x-goog-api-key`, không lưu cứng trong mã nguồn).

### Bước 1: Khởi chạy Backend (Spring Boot — cổng `8081`)
```bash
cd Unit_Test_Generator
mvn spring-boot:run
```
*(Hoặc mở thư mục `Unit_Test_Generator` bằng IntelliJ IDEA qua file `pom.xml` và chạy lớp `UnitTestGeneratorApplication`.)*

### Bước 2: Khởi chạy Frontend (React / Vite — cổng `5173`)
```bash
cd AUTO_UNITTEST_SYSTEM/frontend
npm install
npm run dev
```
Truy cập ứng dụng tại địa chỉ: `http://localhost:5173`

### Bước 3: Tái lập thực nghiệm đối chứng (Tùy chọn)
Chạy các lệnh sau trong thư mục `trickybugs_exp/`:
```bash
# Chấm đa lỗi cô lập từng JVM cho một bài (ví dụ TB04 với bộ test Luồng 2)
python eval_problem.py TB04 l2_tests/TB04_L2_Test.java

# Chạy tự động Luồng 1 (yêu cầu Backend đang chạy tại cổng 8081)
python run_luong1_auto.py TB01
python summarize_l1_eval.py

# Chạy kiểm thử đột biến PITest đối chứng Luồng 1 và Luồng 2
python run_pitest_batch.py TB01
```

---

## 5. Kết quả thực nghiệm đối chứng (TrickyBugs — MSR 2024)

Thực nghiệm đối chứng được thực hiện đồng bộ trên cùng hạ tầng API, cùng mô hình `gemini-3.5-flash-lite` (`temperature = 0.2`) và cùng hệ thống prompt gốc trên **10 bài toán Java chuẩn (`TB01`–`TB10`)** gồm **52 lỗi góc khuất thực tế** và **244 đột biến PITest**:

- **Luồng 1 (L1 — Baseline):** Quy trình 3 pha chạy tự động hoàn toàn qua REST API, không có con người kiểm duyệt.
- **Luồng 2 (L2 — Proposed):** Hệ thống Web 3 Pha có con người rà soát, cụ thể hóa Checklist với **AI Highlight** tại Chốt chặn 1 và kiểm duyệt mã tại Chốt chặn 2.

| Chỉ số đánh giá | Luồng 1 (Baseline) | Luồng 2 (Đề xuất) | Ghi chú |
| :--- | :---: | :---: | :--- |
| **Tỷ lệ bộ kiểm thử hợp lệ trên mã chuẩn (Fixed)** | 51.92% (27/52 — 5/10 bài) | **100.00% (52/52 — 10/10 bài)** | Luồng 2 loại bỏ hoàn toàn 50% tỷ lệ báo động giả |
| **Tỷ lệ phát hiện lỗi thật — Micro (52 bugs)** | 0.00% (0/52) | **57.69% (30/52)** | Bắt trọn 100% lỗi ở 5/10 bài (`TB01, 02, 03, 06, 09`) |
| **Tỷ lệ phát hiện lỗi thật — Macro (10 bài)** | 0.00% | **55.33%** (Median: 66.67%) | Trên nhóm đối đầu công bằng TB-5: **62.96% (17/27)** vs 0.00% |
| **PITest Mutation Score — Micro (244 đột biến)** | 22.54% (55/244) | **91.39% (223/244)** | 3/10 bài đạt 100%, 7/10 bài ≥ 90% |
| **PITest Mutation Score — Macro (10 bài)** | 40.75% | **92.03%** (Std: 7.74%) | Trên nhóm TB-5: **91.84%** vs 81.50% (+10.34%, bất bại) |
| **Độ phủ dòng JaCoCo C0 — Macro** | 89.77% | **89.95%** | Minh chứng thực nghiệm cho hiện tượng "độ phủ ảo" |
| **Điểm AI Trọng tài LLM Judge (/10 — Macro)** | 8.73 (Std: 0.41) | **9.35 (Std: 0.23)** | Tăng +0.62 điểm, giảm 43.9% độ lệch chuẩn |

---

## 6. Tài liệu tham khảo chính

- K. Liu, Y. Liu, Z. Chen, J. M. Zhang, Y. Han, Y. Ma, G. Li, and G. Huang, *"TrickyBugs: A Dataset of Corner-case Bugs in Plausible Programs,"* in *Proc. 21st International Conference on Mining Software Repositories (MSR)*, 2024.
