import React, { useEffect, useRef, useState } from "react";
import Chart from "chart.js/auto";
import CodeEditor from "../Editor/CodeEditor";

const DEFAULT_9_CRITERIA = [
  { id: 1, name: "Độ bám sát đặc tả", englishName: "Specification Alignment" },
  { id: 2, name: "Độ tin cậy của Assertions", englishName: "Assertion Robustness" },
  { id: 3, name: "Tính chính xác khi giả lập", englishName: "Mocking Accuracy" },
  { id: 4, name: "Bao phủ nhánh và điều kiện", englishName: "Branch & Condition Logic" },
  { id: 5, name: "Xử lý ngoại lệ", englishName: "Exception Handling" },
  { id: 6, name: "Bao phủ giá trị biên", englishName: "Boundary Value Testing" },
  { id: 7, name: "Tính độc lập", englishName: "Test Independence" },
  { id: 8, name: "Chuẩn mực đặt tên", englishName: "Naming Convention" },
  { id: 9, name: "Cấu trúc mã sạch", englishName: "Structural Cleanliness" }
];

// Từ điển song ngữ Anh - Việt phục vụ truy vết tự động từ tên hàm @Test về mục Checklist ở Pha 1
const BILINGUAL_KEYWORD_MAP = [
  { en: ["negative", "belowzero", "underzero", "lesszero", "minfloor"], vi: ["âm", "nhỏ hơn 0", "< 0", "chống âm"] },
  { en: ["exception", "invalid", "error", "throw", "null", "empty"], vi: ["ngoại lệ", "lỗi", "không hợp lệ", "ném", "rỗng"] },
  { en: ["boundary", "edge", "limit", "threshold", "min", "max", "cap"], vi: ["biên", "tối thiểu", "tối đa", "ngưỡng", "trần", "sàn", "hạn mức"] },
  { en: ["freeship", "shipping", "delivery", "ship"], vi: ["vận chuyển", "ship", "freeship", "miễn phí", "giao hàng"] },
  { en: ["discount", "voucher", "coupon", "promo"], vi: ["giảm giá", "chiết khấu", "voucher", "mã giảm"] },
  { en: ["override", "priority", "electronics", "flashsale"], vi: ["ghi đè", "ưu tiên", "electronics", "flash sale", "không cho phép"] },
  { en: ["platform", "shop", "subtotal", "temp"], vi: ["sàn", "shop", "tạm tính", "platform"] },
  { en: ["finalamount", "total", "calculate", "payment"], vi: ["tổng thanh toán", "thành tiền", "tổng tiền", "finalamount"] }
];

// 1. Bóc tách thông điệp AssertionFailedError thành Giá trị Kỳ vọng (Expected) và Giá trị Thực tế (Actual)
const parseAssertionFailureDetail = (errorMessage = "") => {
  const msg = String(errorMessage || "");

  // Mẫu 1: expected: <A> but was: <B>
  const stdMatch = msg.match(/expected:\s*<([^>]*)>\s*but\s*was:\s*<([^>]*)>/i);
  if (stdMatch) {
    return {
      type: "VALUE_MISMATCH",
      expected: stdMatch[1],
      actual: stdMatch[2],
      explanation: `Theo Checklist đặc tả, giá trị trả về phải là "${stdMatch[1]}", nhưng hàm Java thực tế lại tính ra "${stdMatch[2]}".`
    };
  }

  // Mẫu 2: Expected X to be thrown, but nothing was thrown
  const throwMissingMatch = msg.match(/Expected\s+([a-zA-Z0-9_.$]+)\s+to\s+be\s+thrown,\s+but\s+nothing\s+was\s+thrown/i);
  if (throwMissingMatch) {
    const exName = throwMissingMatch[1].split(".").pop();
    return {
      type: "MISSING_EXCEPTION",
      expected: `Ném ngoại lệ ${exName}`,
      actual: "Không ném ngoại lệ nào (Hàm chạy qua bình thường)",
      explanation: `Theo Checklist đặc tả, hàm Java bắt buộc phải ném ngoại lệ "${exName}" khi dữ liệu vi phạm, nhưng code Java đã bỏ lọt điều kiện kiểm tra này.`
    };
  }

  // Mẫu 3: Unexpected exception type thrown: expected: <A> but was: <B>
  const wrongExMatch = msg.match(/Unexpected\s+exception\s+type\s+thrown.*expected:\s*<([^>]*)>\s*but\s*was:\s*<([^>]*)>/i);
  if (wrongExMatch) {
    return {
      type: "WRONG_EXCEPTION",
      expected: wrongExMatch[1].split(".").pop(),
      actual: wrongExMatch[2].split(".").pop(),
      explanation: `Hàm Java ném sai loại ngoại lệ so với quy định trong đặc tả.`
    };
  }

  return {
    type: "GENERAL_ASSERTION",
    expected: "Thỏa mãn điều kiện Assert theo Checklist",
    actual: msg.replace(/^org\.opentest4j\.AssertionFailedError:\s*/i, "").trim() || "Vi phạm Assertion",
    explanation: "Kết quả thực thi thực tế của phương thức Java không khớp với định hướng kiểm chứng trong Checklist."
  };
};

// 2. Trích xuất chính xác đoạn code của hàm @Test bị lỗi từ mã nguồn JUnit ở Pha 2 (kèm số dòng)
const extractFailedTestMethodBlock = (junitCode = "", testMethodName = "") => {
  if (!junitCode || !testMethodName) return null;
  const cleanMethodName = String(testMethodName).replace(/\(\)$/, "").trim();
  const lines = junitCode.split(/\r?\n/);

  // Tìm dòng khai báo void <testMethodName>(
  const escapedName = cleanMethodName.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const declRegex = new RegExp(`\\bvoid\\s+${escapedName}\\s*\\(`);

  let declLineIdx = -1;
  for (let i = 0; i < lines.length; i++) {
    if (declRegex.test(lines[i])) {
      declLineIdx = i;
      break;
    }
  }

  if (declLineIdx === -1) return null;

  // Lùi lên trên để lấy luôn cả @Test, @DisplayName và comment đi kèm
  let startLineIdx = declLineIdx;
  while (startLineIdx > 0) {
    const prevLine = lines[startLineIdx - 1].trim();
    if (
      prevLine.startsWith("@") ||
      prevLine.startsWith("//") ||
      prevLine.startsWith("/*") ||
      prevLine.startsWith("*")
    ) {
      startLineIdx--;
    } else {
      break;
    }
  }

  // Đếm ngoặc nhọn { } để tìm dòng kết thúc hàm @Test
  let braceCount = 0;
  let foundOpenBrace = false;
  let endLineIdx = declLineIdx;

  for (let i = declLineIdx; i < lines.length; i++) {
    const line = lines[i];
    for (let ch of line) {
      if (ch === "{") {
        braceCount++;
        foundOpenBrace = true;
      } else if (ch === "}") {
        braceCount--;
      }
    }
    if (foundOpenBrace && braceCount <= 0) {
      endLineIdx = i;
      break;
    }
  }

  const codeLines = [];
  for (let i = startLineIdx; i <= endLineIdx; i++) {
    const lineContent = lines[i];
    const isAssertLine = /\bassert(?:Equals|True|False|Throws|NotNull|Null|That)\b/.test(lineContent);
    codeLines.push({
      lineNumber: i + 1,
      content: lineContent,
      isAssertLine
    });
  }

  return {
    startLine: startLineIdx + 1,
    endLine: endLineIdx + 1,
    rawBlock: lines.slice(startLineIdx, endLineIdx + 1).join("\n"),
    codeLines
  };
};

// Chuẩn hóa chuỗi số trong code Java (VD: 100_000 -> 100000, 100.000 -> 100000)
const extractNormalizedNumbers = (text = "") => {
  const matches = String(text).match(/\b\d+(?:[_.,]\d+)*\b/g) || [];
  return matches
    .map((m) => m.replace(/[_.,]/g, ""))
    .filter((n) => n.length > 0);
};

// 3. Truy vết hàm @Test bị lỗi ở Pha 3 về đúng Mục Checklist (#STT) ở Pha 1
const traceTestMethodToChecklist = (testMethodName = "", methodBlockObj = null, errorMessage = "", scenarios = []) => {
  if (!scenarios || scenarios.length === 0) return null;

  const blockText = methodBlockObj ? methodBlockObj.rawBlock : "";
  const combinedTestContext = `${testMethodName} ${blockText} ${errorMessage}`;

  // Tầng 1: Kiểm tra xem trong @DisplayName, comment hoặc tên hàm có ghi trực tiếp "Checklist #X" hoặc "CL#X" hay không
  const explicitTagMatch = combinedTestContext.match(/(?:Checklist|CL|Mục|Kịch bản)\s*#?\s*(\d+)/i);
  if (explicitTagMatch) {
    const idx = parseInt(explicitTagMatch[1], 10) - 1;
    if (idx >= 0 && idx < scenarios.length) {
      return {
        index: idx,
        stt: idx + 1,
        scenario: scenarios[idx],
        matchConfidence: "EXPLICIT"
      };
    }
  }

  // Tầng 2: Chấm điểm tương đồng ngữ nghĩa (Số liệu đầu vào/đầu ra + Tên biến + Từ khóa Anh-Việt)
  const testNumbers = extractNormalizedNumbers(blockText + " " + errorMessage);
  const lowerMethodAndBlock = combinedTestContext.toLowerCase();

  // Tách các từ trong tên hàm camelCase (VD: testAntiNegativeFinalAmount -> ["anti", "negative", "final", "amount"])
  const camelWords = String(testMethodName)
    .replace(/([a-z])([A-Z])/g, "$1 $2")
    .toLowerCase()
    .split(/[^a-z0-9]+/)
    .filter((w) => w.length >= 3 && w !== "test" && w !== "should" && w !== "when");

  let bestIndex = -1;
  let bestScore = -1;

  scenarios.forEach((sc, idx) => {
    let score = 0;
    const scText = `${sc.scenario_name || ""} ${sc.input_data || ""} ${sc.expected_output || ""} ${sc.flow_type || ""}`;
    const lowerScText = scText.toLowerCase();
    const scNumbers = extractNormalizedNumbers(scText);

    // 2.1. So khớp các con số đặc trưng (như 200000, 50000, 0, 150000...)
    testNumbers.forEach((num) => {
      if (scNumbers.includes(num)) {
        score += num.length >= 4 ? 15 : 6;
      }
    });

    // 2.2. So khớp các tên biến / mã voucher / tên Exception xuất hiện trực tiếp
    const codeIdentifiers = scText.match(/\b[A-Za-z_][A-Za-z0-9_]{2,}\b/g) || [];
    codeIdentifiers.forEach((idToken) => {
      const lowerId = idToken.toLowerCase();
      if (lowerId.length >= 4 && lowerMethodAndBlock.includes(lowerId)) {
        score += 12;
      }
    });

    // 2.3. So khớp từ khóa trong tên hàm @Test qua từ điển Anh - Việt
    BILINGUAL_KEYWORD_MAP.forEach((group) => {
      const hasEnInTest = group.en.some((enWord) => lowerMethodAndBlock.includes(enWord));
      const hasViInChecklist = group.vi.some((viWord) => lowerScText.includes(viWord));
      if (hasEnInTest && hasViInChecklist) {
        score += 18;
      }
    });

    // 2.4. So khớp trực tiếp các từ camelCase
    camelWords.forEach((w) => {
      if (lowerScText.includes(w)) {
        score += 10;
      }
    });

    if (score > bestScore) {
      bestScore = score;
      bestIndex = idx;
    }
  });

  if (bestIndex !== -1 && bestScore > 0) {
    return {
      index: bestIndex,
      stt: bestIndex + 1,
      scenario: scenarios[bestIndex],
      matchConfidence: "SEMANTIC"
    };
  }

  return null;
};

// 4. Phân tích nhật ký lỗi biên dịch ở Rẽ nhánh B (COMPILATION_ERROR) để chỉ rõ dòng code bị lỗi
const parseCompilationErrors = (iterationLogs = [], terminalOutput = "", junitCode = "") => {
  const errorLogs = iterationLogs.filter((l) => l.status === "ERROR" && String(l.title).includes("Rẽ nhánh B"));
  const rawCompilerText =
    (errorLogs.length > 0 ? errorLogs[errorLogs.length - 1].detail : "") || terminalOutput || "";

  const lines = junitCode ? junitCode.split(/\r?\n/) : [];
  const extractedErrors = [];

  // Tìm mẫu lỗi biên dịch Maven: SomeTest.java:[42,15] error: ...
  const mavenErrorRegex = /([A-Za-z0-9_]+\.java):\[(\d+),(\d+)\]\s*(.+)/g;
  let match;
  while ((match = mavenErrorRegex.exec(rawCompilerText)) !== null) {
    const fileName = match[1];
    const lineNum = parseInt(match[2], 10);
    const colNum = parseInt(match[3], 10);
    const errMsg = match[4].trim();

    const codeSnippet =
      fileName.includes("Test") && lineNum >= 1 && lineNum <= lines.length
        ? lines[lineNum - 1].trim()
        : null;

    extractedErrors.push({
      fileName,
      lineNum,
      colNum,
      errMsg,
      codeSnippet
    });
  }

  return {
    extractedErrors,
    rawSnippet: rawCompilerText
  };
};

const Phase3Dashboard = ({
  phase3Result,
  isExecutingPhase3,
  expectedCoverage,
  junitCode,
  scenarios = [],
  onReRunPhase3,
  onFeedbackToPhase2,
  onFeedbackToPhase1
}) => {
  const jacocoCanvasRef = useRef(null);
  const radarCanvasRef = useRef(null);
  const jacocoChartInstance = useRef(null);
  const radarChartInstance = useRef(null);

  const [activeTab, setActiveTab] = useState("terminal");

  const handleReadOnlyCode = () => {
    // Khung xem code ở Pha 3 ở chế độ chỉ đọc (disabled = true)
  };

  // 1. Vẽ Biểu đồ Độ phủ JaCoCo (C0, C1)
  useEffect(() => {
    if (!jacocoCanvasRef.current || !phase3Result || !phase3Result.coverageMetrics) {
      return;
    }

    if (jacocoChartInstance.current) {
      jacocoChartInstance.current.destroy();
    }

    const metrics = phase3Result.coverageMetrics;
    const lineCov = Number(metrics.lineCoverage ?? 0);
    const branchCov = Number(metrics.branchCoverage ?? 0);
    const instrCov = Number(metrics.instructionCoverage ?? lineCov);
    const methodCov = Number(metrics.methodCoverage ?? 0);
    const targetCov = Number(metrics.expectedCoverage ?? expectedCoverage ?? 80);

    const ctx = jacocoCanvasRef.current.getContext("2d");
    jacocoChartInstance.current = new Chart(ctx, {
      type: "bar",
      data: {
        labels: [
          "Độ phủ Dòng (C0 - Line)",
          "Độ phủ Nhánh (C1 - Branch)",
          "Độ phủ Lệnh (Instruction)",
          "Độ phủ Hàm (Method)"
        ],
        datasets: [
          {
            label: "Độ phủ thực tế (%)",
            data: [lineCov, branchCov, instrCov, methodCov],
            backgroundColor: [
              lineCov >= targetCov ? "rgba(16, 185, 129, 0.82)" : "rgba(245, 158, 11, 0.85)",
              branchCov >= targetCov ? "rgba(59, 130, 246, 0.82)" : "rgba(245, 158, 11, 0.85)",
              "rgba(99, 102, 241, 0.80)",
              "rgba(14, 165, 233, 0.80)"
            ],
            borderColor: [
              lineCov >= targetCov ? "#059669" : "#d97706",
              branchCov >= targetCov ? "#2563eb" : "#d97706",
              "#4f46e5",
              "#0284c7"
            ],
            borderWidth: 1.5,
            borderRadius: 8,
            barPercentage: 0.55
          },
          {
            label: `Ngưỡng kỳ vọng (${targetCov}%)`,
            data: [targetCov, targetCov, targetCov, targetCov],
            backgroundColor: "rgba(226, 232, 240, 0.75)",
            borderColor: "#64748b",
            borderWidth: 1.5,
            borderDash: [5, 5],
            borderRadius: 8,
            barPercentage: 0.55
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          y: {
            beginAtZero: true,
            max: 100,
            ticks: {
              callback: (value) => `${value}%`,
              font: { family: "Inter", size: 12 }
            },
            grid: { color: "rgba(226, 232, 240, 0.7)" }
          },
          x: {
            ticks: { font: { family: "Inter", size: 12, weight: "600" } },
            grid: { display: false }
          }
        },
        plugins: {
          legend: {
            position: "top",
            labels: { font: { family: "Inter", size: 12, weight: "600" } }
          },
          tooltip: {
            callbacks: {
              label: (context) => `${context.dataset.label}: ${Number(context.raw).toFixed(1)}%`
            }
          }
        }
      }
    });

    return () => {
      if (jacocoChartInstance.current) {
        jacocoChartInstance.current.destroy();
      }
    };
  }, [phase3Result, expectedCoverage]);

  // 2. Vẽ Biểu đồ Radar Đa giác 9 Tiêu chí LLM Judge
  useEffect(() => {
    if (!radarCanvasRef.current || !phase3Result || !phase3Result.llmJudge) {
      return;
    }

    if (radarChartInstance.current) {
      radarChartInstance.current.destroy();
    }

    const rawCriteria = phase3Result.llmJudge.criteria || [];
    const criteriaList = DEFAULT_9_CRITERIA.map((def, idx) => {
      const found = rawCriteria.find((c) => c.id === def.id) || rawCriteria[idx] || {};
      return {
        ...def,
        score: Number(found.score ?? 0),
        reason: found.reason || ""
      };
    });

    const ctx = radarCanvasRef.current.getContext("2d");
    radarChartInstance.current = new Chart(ctx, {
      type: "radar",
      data: {
        labels: criteriaList.map((c) => `${c.id}. ${c.name}`),
        datasets: [
          {
            label: "Điểm chất lượng Test Case (Thang 10)",
            data: criteriaList.map((c) => c.score),
            backgroundColor: "rgba(79, 70, 229, 0.22)",
            borderColor: "#4f46e5",
            pointBackgroundColor: "#3b82f6",
            pointBorderColor: "#ffffff",
            pointHoverBackgroundColor: "#ffffff",
            pointHoverBorderColor: "#4f46e5",
            borderWidth: 2.5,
            pointRadius: 4
          },
          {
            label: "Mức chuẩn khuyến nghị (8.0/10)",
            data: [8, 8, 8, 8, 8, 8, 8, 8, 8],
            backgroundColor: "rgba(16, 185, 129, 0.05)",
            borderColor: "rgba(16, 185, 129, 0.6)",
            borderDash: [4, 4],
            pointRadius: 0,
            borderWidth: 1.5
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          r: {
            min: 0,
            max: 10,
            ticks: {
              stepSize: 2,
              backdropColor: "transparent",
              font: { family: "Inter", size: 11 }
            },
            pointLabels: {
              font: { family: "Inter", size: 11, weight: "600" },
              color: "#334155"
            },
            grid: { color: "rgba(203, 213, 225, 0.7)" },
            angleLines: { color: "rgba(203, 213, 225, 0.7)" }
          }
        },
        plugins: {
          legend: {
            position: "top",
            labels: { font: { family: "Inter", size: 12, weight: "600" } }
          }
        }
      }
    });

    return () => {
      if (radarChartInstance.current) {
        radarChartInstance.current.destroy();
      }
    };
  }, [phase3Result]);

  // Trạng thái đang chạy ngầm
  if (isExecutingPhase3) {
    return (
      <div className="card phase3-loading-card">
        <div className="phase3-spinner"></div>
        <h3>Đang thực thi ngầm & Đánh giá đa chiều (Pha 3)...</h3>
        <p>
          Hệ thống đang quét bộ lọc bảo mật Regex, gọi <code>ProcessBuilder</code> chạy lệnh{" "}
          <code>mvn test</code> cùng <strong>JaCoCo Agent</strong> và gửi dữ liệu cho{" "}
          <strong>AI Trọng tài (LLM Judge)</strong> chấm 9 tiêu chí.
        </p>
        <div className="phase3-loading-steps">
          <span className="loading-pill">1. Quét Regex Filter</span>
          <span className="loading-pill">2. Chạy mvn test & JaCoCo</span>
          <span className="loading-pill">3. Rẽ nhánh Tự động (A / B / C)</span>
          <span className="loading-pill">4. Chấm điểm 9 Tiêu chí LLM Judge</span>
        </div>

        {/* Nút Hủy thực thi & Quay lại ngay khi đang ở màn hình chờ Pha 3 */}
        <div className="phase3-cancel-actions">
          <button
            type="button"
            className="btn-feedback-phase1"
            onClick={onFeedbackToPhase1}
          >
            ← Hủy & Quay lại Pha 1 (Sửa Checklist)
          </button>
          <button
            type="button"
            className="btn-feedback-phase2"
            onClick={onFeedbackToPhase2}
          >
            ← Hủy & Quay lại Pha 2 (Sửa Code JUnit)
          </button>
        </div>
      </div>
    );
  }

  if (!phase3Result) {
    return (
      <div className="card" style={{ marginTop: "24px", textAlign: "center", padding: "40px" }}>
        <h3 style={{ color: "#334155", marginBottom: "10px" }}>Sẵn sàng thực thi Pha 3</h3>
        <p style={{ color: "#64748b", marginBottom: "20px" }}>
          Nhấn nút bên dưới để chạy kiểm thử ngầm với Maven, đo độ phủ JaCoCo và chấm điểm 9 tiêu chí, hoặc quay về pha trước để chỉnh sửa.
        </p>
        <div style={{ display: "flex", justifyContent: "center", gap: "12px", flexWrap: "wrap" }}>
          <button type="button" className="btn-feedback-phase1" onClick={onFeedbackToPhase1}>
            ← Quay lại Pha 1 (Sửa Checklist)
          </button>
          <button type="button" className="btn-feedback-phase2" onClick={onFeedbackToPhase2}>
            ← Quay lại Pha 2 (Sửa Code JUnit)
          </button>
          <button type="button" className="btn-approve" onClick={onReRunPhase3}>
            Bắt đầu Thực thi Ngầm (mvn test)
          </button>
        </div>
      </div>
    );
  }

  const {
    status,
    message,
    securityViolationDetail,
    compileRetryCount = 0,
    coverageRetryCount = 0,
    testSummary = {},
    failedAssertions = [],
    coverageMetrics = null,
    llmJudge = null,
    iterationLogs = [],
    terminalOutput = ""
  } = phase3Result;

  const getStatusMeta = (st) => {
    switch (st) {
      case "LOGIC_ERROR":
        return {
          label: "RẼ NHÁNH A: PHÁT HIỆN LỖI LOGIC (BẺ GÃY VÒNG LẶP)",
          badgeClass: "badge-red",
          bannerClass: "phase3-banner-error"
        };
      case "SECURITY_VIOLATION":
        return {
          label: "CHẶN BẢO MẬT: VI PHẠM REGEX FILTER",
          badgeClass: "badge-red",
          bannerClass: "phase3-banner-error"
        };
      case "COMPILATION_ERROR":
        return {
          label: "RẼ NHÁNH B: LỖI BIÊN DỊCH / CÚ PHÁP",
          badgeClass: "badge-warning",
          bannerClass: "phase3-banner-warning"
        };
      case "COVERAGE_BELOW_THRESHOLD":
        return {
          label: "RẼ NHÁNH C: TEST PASS 100% (CHƯA ĐẠT NGƯỠNG ĐỘ PHỦ)",
          badgeClass: "badge-warning",
          bannerClass: "phase3-banner-warning"
        };
      default:
        return {
          label: "RẼ NHÁNH C: TEST PASS 100% & ĐẠT NGƯỠNG ĐỘ PHỦ",
          badgeClass: "badge-green",
          bannerClass: "phase3-banner-success"
        };
    }
  };

  const statusMeta = getStatusMeta(status);

  const mergedCriteria = DEFAULT_9_CRITERIA.map((def, idx) => {
    const rawList = llmJudge?.criteria || [];
    const found = rawList.find((c) => c.id === def.id) || rawList[idx] || {};
    return {
      ...def,
      score: Number(found.score ?? 0),
      reason: found.reason || "Chưa có nhận xét chi tiết cho tiêu chí này."
    };
  });

  const getScoreColor = (score) => {
    if (score >= 8.0) return "#166534";
    if (score >= 6.0) return "#b45309";
    return "#991b1b";
  };

  const getScoreBg = (score) => {
    if (score >= 8.0) return "#dcfce7";
    if (score >= 6.0) return "#fef3c7";
    return "#fee2e2";
  };

  const compilationDiag =
    status === "COMPILATION_ERROR"
      ? parseCompilationErrors(iterationLogs, terminalOutput, junitCode)
      : null;

  return (
    <div className="phase3-container">
      {/* 1. BANNER TỔNG QUAN KẾT QUẢ THỰC THI & BỘ LỌC TỰ ĐỘNG */}
      <div className={`card phase3-status-banner ${statusMeta.bannerClass}`}>
        <div className="phase3-banner-header">
          <div>
            <span className={`badge ${statusMeta.badgeClass}`} style={{ marginBottom: "10px" }}>
              {statusMeta.label}
            </span>
            <h2 style={{ fontSize: "20px", color: "#0f172a", marginBottom: "6px" }}>
              Báo cáo Thực thi Ngầm & Đánh giá Chất lượng Đa chiều
            </h2>
            <p style={{ fontSize: "14px", color: "#475569", margin: 0 }}>
              {message || "Đã hoàn tất tiến trình thực thi và phân tích kết quả."}
            </p>
          </div>

          <div className="phase3-quick-actions">
            <button className="btn-rerun-phase3" onClick={onReRunPhase3}>
              <svg width="16" height="16" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"
                />
              </svg>
              Chạy lại Pha 3
            </button>
          </div>
        </div>

        {/* Thống kê số lượng Test & Số vòng lặp tự động */}
        <div className="phase3-kpi-grid">
          <div className="phase3-kpi-item">
            <span className="kpi-label">Tổng số Test Case</span>
            <span className="kpi-value">{testSummary.totalTests ?? 0}</span>
          </div>
          <div className="phase3-kpi-item kpi-pass">
            <span className="kpi-label">Test Pass</span>
            <span className="kpi-value">{testSummary.passed ?? 0}</span>
          </div>
          <div className="phase3-kpi-item kpi-fail">
            <span className="kpi-label">Lỗi Logic (AssertionFailed)</span>
            <span className="kpi-value">{testSummary.failures ?? 0}</span>
          </div>
          <div className="phase3-kpi-item">
            <span className="kpi-label">Tự sửa lỗi Cú pháp (Nhánh B)</span>
            <span className="kpi-value">{compileRetryCount} / 3 lần</span>
          </div>
          <div className="phase3-kpi-item">
            <span className="kpi-label">Bổ sung Test Độ phủ (Nhánh C)</span>
            <span className="kpi-value">{coverageRetryCount} / 3 lần</span>
          </div>
          <div className="phase3-kpi-item">
            <span className="kpi-label">Thời gian chạy CLI</span>
            <span className="kpi-value">
              {testSummary.executionTimeMs ? `${(testSummary.executionTimeMs / 1000).toFixed(2)}s` : "N/A"}
            </span>
          </div>
        </div>
      </div>

      {/* 2. KHỐI CẢNH BÁO ĐỎ KHI VI PHẠM BẢO MẬT REGEX FILTER */}
      {status === "SECURITY_VIOLATION" && (
        <div className="card phase3-alert-box alert-security">
          <div className="alert-box-header">
            <svg width="24" height="24" fill="none" stroke="#dc2626" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
              />
            </svg>
            <h3>Bộ lọc Bảo mật Tĩnh (Regex Hard-Blocking) đã hủy tiến trình!</h3>
          </div>
          <p>
            Hệ thống phát hiện từ khóa hoặc lời gọi hệ thống nguy hiểm trong mã nguồn và đã chặn thực thi trước khi gọi{" "}
            <code>mvn test</code> để bảo vệ máy chủ.
          </p>
          {securityViolationDetail && (
            <div className="security-detail-code">
              <strong>Chi tiết vi phạm:</strong> {securityViolationDetail}
            </div>
          )}
        </div>
      )}

      {/* 3. KHỐI CHẨN ĐOÁN CHI TIẾT RẼ NHÁNH A: TRUY VẾT MỤC CHECKLIST PHA 1 & HÀM @TEST PHA 2 */}
      {status === "LOGIC_ERROR" && (
        <div className="card phase3-alert-box alert-logic-error">
          <div className="alert-box-header">
            <svg width="26" height="26" fill="none" stroke="#dc2626" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M10 14l2-2m0 0l2-2m-2 2l-2-2m2 2l2 2m7-2a9 9 0 11-18 0 9 9 0 0118 0z"
              />
            </svg>
            <div>
              <h3>CẢNH BÁO ĐỎ (Rẽ nhánh A): Phát hiện xung đột Logic giữa Mã nguồn và Checklist Đặc tả!</h3>
              <span>
                (Bắt được <code>AssertionFailedError</code>: Hệ thống đã bẻ gãy vòng lặp, nghiêm cấm AI tự sửa lệnh Assert để che giấu lỗi)
              </span>
            </div>
          </div>

          <p style={{ marginTop: "10px", marginBottom: "16px", color: "#7f1d1d", fontSize: "13.8px", lineHeight: "1.5" }}>
            Dưới đây là <strong>báo cáo truy vết chi tiết</strong> chỉ rõ: <strong>(1) Sai lệch kết quả cụ thể</strong>,{" "}
            <strong>(2) Mục Checklist số mấy ở Pha 1 đang bị vi phạm</strong>, và{" "}
            <strong>(3) Đoạn code hàm <code>@Test</code> nào ở Pha 2 cần xem lại</strong>:
          </p>

          {failedAssertions.length > 0 && (
            <div className="failed-assertions-list">
              {failedAssertions.map((fa, idx) => {
                const parsedDiff = parseAssertionFailureDetail(fa.errorMessage);
                const methodBlock = extractFailedTestMethodBlock(junitCode, fa.testMethod);
                const tracedChecklist = traceTestMethodToChecklist(
                  fa.testMethod,
                  methodBlock,
                  fa.errorMessage,
                  scenarios
                );

                return (
                  <div key={idx} className="failed-assertion-item">
                    {/* Tiêu đề lỗi + Tên hàm @Test tại Pha 2 */}
                    <div className="fa-header-bar">
                      <div className="fa-method">
                        <span className="badge badge-red">LỖI LOGIC #{idx + 1}</span>
                        <span className="fa-method-label">Hàm kiểm thử tại Pha 2:</span>
                        <code className="fa-method-name">{fa.testMethod}()</code>
                        {methodBlock && (
                          <span className="fa-line-badge">
                            📍 Dòng {methodBlock.startLine} – {methodBlock.endLine} (Pha 2)
                          </span>
                        )}
                      </div>

                      <div className="fa-quick-links">
                        <button
                          type="button"
                          className="btn-trace-action btn-trace-p1"
                          onClick={onFeedbackToPhase1}
                        >
                          🔍 Kiểm tra Checklist (Pha 1)
                        </button>
                        <button
                          type="button"
                          className="btn-trace-action btn-trace-p2"
                          onClick={onFeedbackToPhase2}
                        >
                          🛠️ Xem hàm Test này (Pha 2)
                        </button>
                      </div>
                    </div>

                    {/* Khối 1: So sánh trực quan Giá trị Kỳ vọng vs Giá trị Thực tế */}
                    <div className="fa-diff-grid">
                      <div className="fa-diff-box diff-expected">
                        <span className="diff-box-title">
                          🟢 KẾT QUẢ MONG ĐỢI (Theo Đặc tả / Checklist Pha 1)
                        </span>
                        <code className="diff-box-value">{parsedDiff.expected}</code>
                      </div>
                      <div className="fa-diff-box diff-actual">
                        <span className="diff-box-title">
                          🔴 KẾT QUẢ THỰC TẾ (Do hàm Java hiện tại trả về)
                        </span>
                        <code className="diff-box-value">{parsedDiff.actual}</code>
                      </div>
                    </div>

                    <div className="fa-explanation-banner">
                      <strong>💡 Chẩn đoán nguyên nhân:</strong> {parsedDiff.explanation}
                    </div>

                    {/* Khối 2: Truy vết ngược về Mục Checklist ở Pha 1 và Hàm @Test ở Pha 2 */}
                    <div className="fa-trace-columns">
                      {/* Cột trái: Mục Checklist số mấy ở Pha 1 có vấn đề */}
                      <div className="fa-trace-card trace-checklist-card">
                        <div className="trace-card-header">
                          <span className="trace-step-pill pill-p1">TRUY VẾT PHA 1</span>
                          <strong>Mục Checklist cần rà soát / bị vi phạm</strong>
                        </div>

                        {tracedChecklist ? (
                          <div className="traced-checklist-content">
                            <div className="traced-cl-top">
                              <span className="traced-cl-stt">Checklist #{tracedChecklist.stt}</span>
                              <span className="traced-cl-flow">
                                {tracedChecklist.scenario.flow_type || "Luồng chính"}
                              </span>
                            </div>
                            <div className="traced-cl-field">
                              <span>Hạng mục (Mục tiêu):</span>
                              <strong>{tracedChecklist.scenario.scenario_name}</strong>
                            </div>
                            <div className="traced-cl-field">
                              <span>Điều kiện & Dữ liệu đầu vào:</span>
                              <p>{tracedChecklist.scenario.input_data}</p>
                            </div>
                            <div className="traced-cl-field">
                              <span>Định hướng kiểm chứng (Assertion):</span>
                              <p className="traced-cl-expected">{tracedChecklist.scenario.expected_output}</p>
                            </div>
                          </div>
                        ) : (
                          <div className="traced-checklist-empty">
                            Hàm <code>{fa.testMethod}()</code> kiểm tra quy tắc liên quan đến giá trị{" "}
                            <code>{parsedDiff.expected}</code>. Bạn có thể bấm{" "}
                            <strong>"Kiểm tra Checklist (Pha 1)"</strong> để rà soát lại danh sách.
                          </div>
                        )}
                      </div>

                      {/* Cột phải: Đoạn code hàm @Test cụ thể ở Pha 2 */}
                      <div className="fa-trace-card trace-code-card">
                        <div className="trace-card-header">
                          <span className="trace-step-pill pill-p2">TRUY VẾT PHA 2</span>
                          <strong>
                            Đoạn mã hàm <code>@{fa.testMethod}</code> cần xem lại
                          </strong>
                        </div>

                        {methodBlock ? (
                          <div className="traced-code-snippet">
                            {methodBlock.codeLines.map((ln) => (
                              <div
                                key={ln.lineNumber}
                                className={`snippet-line ${ln.isAssertLine ? "snippet-line-error" : ""}`}
                              >
                                <span className="snippet-line-num">{ln.lineNumber}</span>
                                <span className="snippet-line-code">{ln.content}</span>
                              </div>
                            ))}
                          </div>
                        ) : (
                          <div className="fa-message">{fa.errorMessage}</div>
                        )}
                      </div>
                    </div>

                    {/* Log kỹ thuật gốc từ JUnit Surefire */}
                    <details className="fa-raw-details">
                      <summary>Xem thông điệp ngoại lệ gốc từ JUnit Surefire</summary>
                      <div className="fa-message" style={{ marginTop: "6px" }}>
                        {fa.errorMessage}
                      </div>
                    </details>
                  </div>
                );
              })}
            </div>
          )}

          <div className="fa-resolution-guide">
            <strong>📌 Hướng xử lý đề xuất:</strong>
            <ul>
              <li>
                <strong>Trường hợp 1 (Mã nguồn Java viết sai công thức/điều kiện so với Đặc tả):</strong> Sửa trực tiếp lỗi logic ở khung{" "}
                <strong>"Mã nguồn Java cần Test"</strong> phía trên và nhấn nút <strong>"Chạy lại Pha 3"</strong>.
              </li>
              <li>
                <strong>Trường hợp 2 (Mục Checklist ở Pha 1 hoặc hàm Test ở Pha 2 tính nhầm giá trị kỳ vọng):</strong> Nhấn nút{" "}
                <strong>"Kiểm tra Checklist (Pha 1)"</strong> để sửa lại mục Checklist tương ứng hoặc{" "}
                <strong>"Xem hàm Test này (Pha 2)"</strong> để chỉnh lại câu lệnh <code>assertEquals</code>.
              </li>
            </ul>
          </div>
        </div>
      )}

      {/* 4. KHỐI CHẨN ĐOÁN CHI TIẾT RẼ NHÁNH B: LỖI CÚ PHÁP / BIÊN DỊCH (COMPILATION ERROR) */}
      {status === "COMPILATION_ERROR" && compilationDiag && (
        <div className="card phase3-alert-box alert-compile-error">
          <div className="alert-box-header">
            <svg width="26" height="26" fill="none" stroke="#d97706" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
              />
            </svg>
            <div>
              <h3 style={{ color: "#92400e" }}>
                CHẨN ĐOÁN RẼ NHÁNH B: Phát hiện Lỗi Cú pháp / Biên dịch trong Mã nguồn!
              </h3>
              <span style={{ color: "#b45309" }}>
                (Trình biên dịch Maven phát hiện lỗi cú pháp hoặc sai tên hàm/kiểu dữ liệu cần chỉnh sửa ở Pha 2)
              </span>
            </div>
          </div>

          {compilationDiag.extractedErrors.length > 0 ? (
            <div className="compile-errors-list">
              {compilationDiag.extractedErrors.map((err, i) => (
                <div key={i} className="compile-error-item">
                  <div className="compile-error-top">
                    <span className="badge badge-warning">
                      📍 {err.fileName} — Dòng {err.lineNum} (Cột {err.colNum})
                    </span>
                    <strong className="compile-error-msg">{err.errMsg}</strong>
                  </div>
                  {err.codeSnippet && (
                    <div className="compile-error-code">
                      <span>Dòng {err.lineNum} tại Pha 2:</span>
                      <code>{err.codeSnippet}</code>
                    </div>
                  )}
                </div>
              ))}
            </div>
          ) : (
            <pre className="compile-raw-box">{compilationDiag.rawSnippet}</pre>
          )}

          <div style={{ marginTop: "14px", display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <button type="button" className="btn-feedback-phase2" onClick={onFeedbackToPhase2}>
              🛠️ Quay lại Pha 2 để sửa dòng code bị lỗi biên dịch
            </button>
          </div>
        </div>
      )}

      {/* 5. NHẬT KÝ TIẾN TRÌNH TỰ ĐỘNG */}
      {iterationLogs && iterationLogs.length > 0 && (
        <div className="card" style={{ marginTop: "24px" }}>
          <div className="card-title">
            <svg width="18" height="18" fill="none" stroke="#3b82f6" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"
              />
            </svg>
            Nhật ký Bộ lọc Kiểm tra Tự động & Vòng lặp Tinh chỉnh
          </div>
          <div className="iteration-timeline">
            {iterationLogs.map((log, index) => (
              <div key={index} className="timeline-item">
                <div
                  className={`timeline-dot ${
                    log.status === "SUCCESS" ? "dot-green" : log.status === "ERROR" ? "dot-red" : "dot-blue"
                  }`}
                >
                  {log.step || index + 1}
                </div>
                <div className="timeline-content">
                  <div className="timeline-title">{log.title}</div>
                  <div className="timeline-detail">{log.detail}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 6. KHU VỰC 2 BIỂU ĐỒ TRỰC QUAN: JACOCO COVERAGE & RADAR 9 TIÊU CHÍ */}
      {(coverageMetrics || llmJudge) && (
        <div className="phase3-charts-grid">
          {/* Biểu đồ trái: Độ phủ JaCoCo (Hộp trắng) */}
          <div className="card">
            <div className="card-title" style={{ justifyContent: "space-between" }}>
              <span style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                <svg width="18" height="18" fill="none" stroke="#10b981" viewBox="0 0 24 24">
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z"
                  />
                </svg>
                Đo lường Độ phủ Hộp trắng (JaCoCo C0, C1)
              </span>
              {coverageMetrics && (
                <span className={`badge ${coverageMetrics.meetsThreshold ? "badge-green" : "badge-warning"}`}>
                  {coverageMetrics.meetsThreshold ? "Đạt ngưỡng kỳ vọng" : `Kỳ vọng: ${expectedCoverage}%`}
                </span>
              )}
            </div>

            {coverageMetrics ? (
              <>
                <div className="jacoco-summary-cards">
                  <div className="jacoco-mini-card">
                    <span className="mini-label">Độ phủ Dòng (C0)</span>
                    <strong className="mini-value" style={{ color: "#059669" }}>
                      {Number(coverageMetrics.lineCoverage ?? 0).toFixed(1)}%
                    </strong>
                    <span className="mini-sub">
                      ({coverageMetrics.coveredLines ?? 0}/{coverageMetrics.totalLines ?? 0} dòng)
                    </span>
                  </div>
                  <div className="jacoco-mini-card">
                    <span className="mini-label">Độ phủ Nhánh (C1)</span>
                    <strong className="mini-value" style={{ color: "#2563eb" }}>
                      {Number(coverageMetrics.branchCoverage ?? 0).toFixed(1)}%
                    </strong>
                    <span className="mini-sub">
                      ({coverageMetrics.coveredBranches ?? 0}/{coverageMetrics.totalBranches ?? 0} nhánh)
                    </span>
                  </div>
                  <div className="jacoco-mini-card">
                    <span className="mini-label">Ngưỡng Kỳ vọng</span>
                    <strong className="mini-value" style={{ color: "#475569" }}>
                      {Number(coverageMetrics.expectedCoverage ?? expectedCoverage ?? 80).toFixed(0)}%
                    </strong>
                    <span className="mini-sub">Mục tiêu đầu vào</span>
                  </div>
                </div>

                <div className="chart-canvas-wrapper">
                  <canvas ref={jacocoCanvasRef}></canvas>
                </div>
              </>
            ) : (
              <div className="empty-chart-box">
                Chưa có số liệu JaCoCo (Do tiến trình dừng ở bước kiểm tra biên dịch hoặc bảo mật).
              </div>
            )}
          </div>

          {/* Biểu đồ phải: AI Trọng tài chấm 9 tiêu chí (Biểu đồ Radar đa giác) */}
          <div className="card">
            <div className="card-title" style={{ justifyContent: "space-between" }}>
              <span style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                <svg width="18" height="18" fill="none" stroke="#4f46e5" viewBox="0 0 24 24">
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M11 3.055A9.001 9.001 0 1020.945 13H11V3.055z"
                  />
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M20.488 9H15V3.512A9.025 9.025 0 0120.488 9z"
                  />
                </svg>
                Biểu đồ Radar Đa giác (9 Tiêu chí LLM Judge)
              </span>
              {llmJudge && (
                <span className="badge badge-primary">
                  Điểm TB: {Number(llmJudge.overallScore ?? 0).toFixed(1)} / 10
                </span>
              )}
            </div>

            {llmJudge ? (
              <>
                {llmJudge.summaryComment && (
                  <div className="judge-summary-note">
                    <strong>Nhận xét từ AI Trọng tài:</strong> {llmJudge.summaryComment}
                  </div>
                )}
                <div className="chart-canvas-wrapper radar-wrapper">
                  <canvas ref={radarCanvasRef}></canvas>
                </div>
              </>
            ) : (
              <div className="empty-chart-box">
                AI Trọng tài chỉ chấm điểm khi bộ Test biên dịch thành công và vượt qua bộ lọc bảo mật.
              </div>
            )}
          </div>
        </div>
      )}

      {/* 7. BẢNG CHI TIẾT 9 TIÊU CHÍ ĐÁNH GIÁ CHẤT LƯỢNG CỦA AI TRỌNG TÀI */}
      {llmJudge && (
        <div className="card" style={{ marginTop: "24px" }}>
          <div className="card-title">
            <svg width="18" height="18" fill="none" stroke="#4f46e5" viewBox="0 0 24 24">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"
              />
            </svg>
            Chi tiết Đánh giá 9 Tiêu chí Chất lượng Kiểm thử (LLM Judge)
          </div>

          <div className="criteria-grid">
            {mergedCriteria.map((item) => (
              <div key={item.id} className="criteria-card">
                <div className="criteria-card-header">
                  <div>
                    <div className="criteria-title">
                      {item.id}. {item.name}
                    </div>
                    <div className="criteria-subtitle">{item.englishName}</div>
                  </div>
                  <div
                    className="criteria-score-badge"
                    style={{
                      backgroundColor: getScoreBg(item.score),
                      color: getScoreColor(item.score)
                    }}
                  >
                    {item.score.toFixed(1)}/10
                  </div>
                </div>
                <p className="criteria-reason">{item.reason}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 8. KHUNG XEM LOG TERMINAL (MVN TEST) & MÃ JUNIT CUỐI CÙNG */}
      <div className="card" style={{ marginTop: "24px" }}>
        <div className="phase3-tabs-header">
          <div className="phase3-tabs">
            <button
              type="button"
              className={`phase3-tab-btn ${activeTab === "terminal" ? "active" : ""}`}
              onClick={() => setActiveTab("terminal")}
            >
              Terminal Output (mvn test & JaCoCo)
            </button>
            <button
              type="button"
              className={`phase3-tab-btn ${activeTab === "code" ? "active" : ""}`}
              onClick={() => setActiveTab("code")}
            >
              Mã nguồn JUnit Thực thi Cuối cùng
            </button>
          </div>
        </div>

        {activeTab === "terminal" ? (
          <pre className="terminal-console">
            {terminalOutput || "Không có dữ liệu log từ tiến trình mvn test."}
          </pre>
        ) : (
          React.createElement(CodeEditor, {
            value: junitCode,
            onChange: handleReadOnlyCode,
            disabled: true
          })
        )}
      </div>

      {/* 9. VÒNG LẶP CẢI TIẾN TỪ KẾT QUẢ (FEEDBACK LOOP) */}
      <div className="card phase3-feedback-loop">
        <div className="feedback-loop-info">
          <h4>Vòng lặp Cải tiến từ Kết quả (Feedback Loop)</h4>
          <p>
            Điều hướng ngược về các pha trước để tinh chỉnh mã JUnit hoặc bổ sung Checklist kiểm thử mà vẫn{" "}
            <strong>giữ nguyên toàn bộ trạng thái dữ liệu hiện tại</strong>.
          </p>
        </div>

        <div className="feedback-loop-buttons">
          <button
            type="button"
            className="btn-feedback-phase1"
            onClick={onFeedbackToPhase1}
          >
            Quay lại Pha 1 (Bổ sung / Sửa Checklist)
          </button>

          <button
            type="button"
            className="btn-feedback-phase2"
            onClick={onFeedbackToPhase2}
          >
            Quay lại Pha 2 (Tự tay sửa nhanh Code JUnit)
          </button>
        </div>
      </div>
    </div>
  );
};

export default Phase3Dashboard;