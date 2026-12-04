import { useState, useEffect, useRef } from "react";
import { generateScenarios, generateJUnitCode, executePhase3 } from "../services/apiService";

export const useTestFlow = () => {
  // Ref quản lý AbortController để ngắt API ngay lập tức khi người dùng hủy / lùi pha / tạo phiên mới
  const abortControllerRef = useRef(null);

  const abortOngoingRequest = () => {
    if (abortControllerRef.current) {
      abortControllerRef.current.abort();
      abortControllerRef.current = null;
    }
  };

  // 1. Khởi tạo State từ sessionStorage
  const [javaCode, setJavaCode] = useState(() => sessionStorage.getItem("ut_javaCode") || "");
  const [spec, setSpec] = useState(() => sessionStorage.getItem("ut_spec") || "");
  const [highlightedSpec, setHighlightedSpec] = useState(() => sessionStorage.getItem("ut_highlightedSpec") || "");
  const [coverage, setCoverage] = useState(() => parseInt(sessionStorage.getItem("ut_coverage")) || 80);
  
  const [scenarios, setScenarios] = useState(() => {
    const savedScenarios = sessionStorage.getItem("ut_scenarios");
    return savedScenarios ? JSON.parse(savedScenarios) : [];
  });
  
  const [currentPhase, setCurrentPhase] = useState(() => parseInt(sessionStorage.getItem("ut_currentPhase")) || 1);
  
  // STATE CHO PHA 2
  const [junitCode, setJunitCode] = useState(() => sessionStorage.getItem("ut_junitCode") || "");
  const [isGeneratingCode, setIsGeneratingCode] = useState(false);

  // STATE CHO PHA 3
  const [phase3Result, setPhase3Result] = useState(() => {
    const savedResult = sessionStorage.getItem("ut_phase3Result");
    try {
      return savedResult ? JSON.parse(savedResult) : null;
    } catch (e) {
      return null;
    }
  });
  const [isExecutingPhase3, setIsExecutingPhase3] = useState(false);

  const [isLoading, setIsLoading] = useState(false);
  const [alert, setAlert] = useState({ type: "", text: "" });

  const isReviewing = scenarios.length > 0 && currentPhase === 1;

  // 2. Đồng bộ State với sessionStorage
  useEffect(() => {
    sessionStorage.setItem("ut_javaCode", javaCode);
    sessionStorage.setItem("ut_spec", spec);
    sessionStorage.setItem("ut_highlightedSpec", highlightedSpec);
    sessionStorage.setItem("ut_coverage", coverage);
    sessionStorage.setItem("ut_scenarios", JSON.stringify(scenarios));
    sessionStorage.setItem("ut_currentPhase", currentPhase);
    sessionStorage.setItem("ut_junitCode", junitCode);
    if (phase3Result) {
      sessionStorage.setItem("ut_phase3Result", JSON.stringify(phase3Result));
    } else {
      sessionStorage.removeItem("ut_phase3Result");
    }
  }, [javaCode, spec, highlightedSpec, coverage, scenarios, currentPhase, junitCode, phase3Result]);

  const isJavaCodeValid = (code) => {
    const codeClean = code.trim();
    if (codeClean.length < 20) {
      return { valid: false, message: "Mã nguồn quá ngắn. Vui lòng nhập mã nguồn Java hợp lệ." };
    }
    const basicJavaKeywordsRegex = /(?:public|protected|private)?\s*(?:class|interface|enum|record)\s+\w+/;
    if (!basicJavaKeywordsRegex.test(codeClean)) {
      return { valid: false, message: "Không tìm thấy cấu trúc class/interface Java. Bạn có chắc đây là mã Java không?" };
    }
    const codeWithoutComments = codeClean.replace(/\/\*[\s\S]*?\*\//g, "").replace(/\/\/.*/g, "").trim();
    if (codeWithoutComments.length === 0) {
      return { valid: false, message: "Mã nguồn không được chỉ chứa toàn comment." };
    }
    return { valid: true };
  };

  const cleanMarkdownCode = (rawCode) => {
    if (!rawCode) return "";
    let cleanCode = rawCode.trim();
    if (cleanCode.startsWith("```java")) {
      cleanCode = cleanCode.substring(7);
    } else if (cleanCode.startsWith("```")) {
      cleanCode = cleanCode.substring(3);
    }
    if (cleanCode.endsWith("```")) {
      cleanCode = cleanCode.substring(0, cleanCode.length - 3);
    }
    return cleanCode.trim();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!javaCode.trim() || !spec.trim()) {
      setAlert({ type: "error", text: "Vui lòng nhập đầy đủ Mã nguồn Java và Đặc tả nghiệp vụ." });
      return;
    }
    const codeValidation = isJavaCodeValid(javaCode);
    if (!codeValidation.valid) {
      setAlert({ type: "error", text: codeValidation.message });
      return;
    }
    
    abortOngoingRequest();
    const controller = new AbortController();
    abortControllerRef.current = controller;

    setIsLoading(true);
    setAlert({ type: "", text: "" }); 
    setScenarios([]); 
    setHighlightedSpec("");
    setJunitCode("");
    setPhase3Result(null);

    try {
      const jsonResult = await generateScenarios(javaCode, spec, parseInt(coverage), controller.signal);
      if (jsonResult && jsonResult.test_scenarios) {
        const scenariosWithId = jsonResult.test_scenarios.map((s) => ({
          ...s,
          _id: crypto.randomUUID()
        }));
        setScenarios(scenariosWithId);
        if (jsonResult.highlighted_spec) {
          setHighlightedSpec(jsonResult.highlighted_spec);
        }
        setCurrentPhase(1); 
        setAlert({
          type: "success",
          text: "Phân tích đặc tả & AI Highlight thành công! Vui lòng đối chiếu văn bản Đặc tả (cột trái) với Checklist kiểm thử phác thảo (cột phải) bên dưới."
        });
      } else {
        setAlert({ type: "error", text: "Dữ liệu trả về không đúng định dạng Schema mong đợi." });
      }
    } catch (error) {
      if (error.name === "AbortError") return;
      setAlert({ type: "error", text: "Lỗi: " + error.message });
    } finally {
      if (abortControllerRef.current === controller) {
        setIsLoading(false);
        abortControllerRef.current = null;
      }
    }
  };

  const handleScenarioChange = (index, field, value) => {
    const updatedScenarios = [...scenarios];
    updatedScenarios[index] = { ...updatedScenarios[index], [field]: value };
    setScenarios(updatedScenarios);
  };

  const handleAddScenario = () =>
    setScenarios([
      ...scenarios,
      {
        _id: crypto.randomUUID(),
        scenario_name: "",
        input_data: "",
        expected_output: "",
        flow_type: "Luồng chính",
        source_context: ""
      }
    ]);

  const handleDeleteScenario = (indexToRemove) =>
    setScenarios(scenarios.filter((_, index) => index !== indexToRemove));
  
  const handleRejectScenario = () => {
    abortOngoingRequest();
    setScenarios([]);
    setHighlightedSpec("");
    setJunitCode("");
    setPhase3Result(null);
    setCurrentPhase(1);
    setAlert({ type: "error", text: "Đã hủy danh sách Checklist. Vui lòng chỉnh sửa đặc tả và phân tích lại." });
  };

  const handleApproveScenario = () => {
    if (scenarios.length === 0) {
      setAlert({
        type: "error",
        text: "Danh sách Checklist đang trống. Vui lòng giữ lại hoặc thêm ít nhất 1 mục trước khi chuyển sang Pha 2."
      });
      return;
    }
    setCurrentPhase(2);
    setAlert({
      type: "success",
      text: `Đã chốt ${scenarios.length} mục trong Checklist kiểm thử! Sẵn sàng chuyển dữ liệu sang Pha 2 để sinh mã kiểm thử JUnit 5...`
    });
  };

  const handleBackToPhase1 = () => {
    abortOngoingRequest();
    setIsLoading(false);
    setIsGeneratingCode(false);
    setIsExecutingPhase3(false);
    setCurrentPhase(1);
    setPhase3Result(null);
    setAlert({
      type: "info",
      text: "Đã quay lại Pha 1. Bạn có thể tiếp tục đối chiếu AI Highlight và bổ sung hoặc chỉnh sửa Checklist kiểm thử."
    });
  };

  // --- CÁC HÀM XỬ LÝ PHA 2 ---
  const handleGenerateJUnit = async () => {
    if (scenarios.length === 0) {
      setAlert({ type: "error", text: "Danh sách Checklist đang trống. Vui lòng quay lại Pha 1 để thêm mục kiểm thử." });
      return;
    }

    abortOngoingRequest();
    const controller = new AbortController();
    abortControllerRef.current = controller;

    setIsGeneratingCode(true);
    setAlert({ type: "info", text: "AI đang chuyển hóa Checklist thành mã nguồn kiểm thử JUnit 5. Vui lòng đợi..." });
    
    try {
      const generatedCode = await generateJUnitCode(javaCode, scenarios, controller.signal);
      const cleanCode = cleanMarkdownCode(generatedCode);
      setJunitCode(cleanCode);
      setAlert({ type: "success", text: "Sinh mã JUnit thành công! Vui lòng kiểm duyệt và tiến hành chạy ngầm." });
    } catch (error) {
      if (error.name === "AbortError") return;
      setAlert({ type: "error", text: "Lỗi sinh code: " + error.message });
    } finally {
      if (abortControllerRef.current === controller) {
        setIsGeneratingCode(false);
        abortControllerRef.current = null;
      }
    }
  };

  // --- CÁC HÀM XỬ LÝ PHA 3 & VÒNG LẶP CẢI TIẾN (FEEDBACK LOOP) ---
  const handleApproveJUnitAndRun = async () => {
    if (!junitCode.trim()) {
      setAlert({ type: "error", text: "Mã nguồn JUnit đang trống. Vui lòng sinh hoặc nhập mã JUnit trước khi chạy." });
      return;
    }
    const codeValidation = isJavaCodeValid(javaCode);
    if (!codeValidation.valid) {
      setAlert({ type: "error", text: "Mã nguồn Java cần test không hợp lệ: " + codeValidation.message });
      return;
    }

    abortOngoingRequest();
    const controller = new AbortController();
    abortControllerRef.current = controller;

    setCurrentPhase(3);
    setIsExecutingPhase3(true);
    setAlert({
      type: "info",
      text: "Đang quét bảo mật Regex, chạy ngầm lệnh `mvn test` kèm JaCoCo Agent và chấm điểm 9 tiêu chí qua AI Trọng tài..."
    });

    try {
      const result = await executePhase3(
        javaCode,
        spec,
        parseInt(coverage) || 80,
        scenarios,
        junitCode,
        controller.signal
      );

      setPhase3Result(result);

      if (result && result.finalJunitCode) {
        setJunitCode(cleanMarkdownCode(result.finalJunitCode));
      }

      if (result.status === "LOGIC_ERROR") {
        setAlert({
          type: "error",
          text: "CẢNH BÁO ĐỎ (Rẽ nhánh A): Phát hiện lỗi AssertionFailedError! Code Java sai logic so với Checklist đặc tả đã duyệt."
        });
      } else if (result.status === "SECURITY_VIOLATION") {
        setAlert({
          type: "error",
          text: "VI PHẠM BẢO MẬT: Bộ lọc Regex đã chặn thực thi do phát hiện từ khóa hệ thống nguy hiểm."
        });
      } else if (result.status === "COMPILATION_ERROR") {
        setAlert({
          type: "error",
          text: "LỖI BIÊN DỊCH (Rẽ nhánh B): Mã kiểm thử vẫn còn lỗi cú pháp sau 3 lần AI tự động sửa."
        });
      } else if (result.status === "COVERAGE_BELOW_THRESHOLD") {
        setAlert({
          type: "info",
          text: "Test Pass 100% nhưng độ phủ thực tế chưa đạt ngưỡng kỳ vọng sau 3 lần bổ sung. Bạn có thể xem báo cáo và cải tiến thêm."
        });
      } else {
        setAlert({
          type: "success",
          text: "Hoàn tất thực thi Pha 3! Test Pass 100%, đạt ngưỡng độ phủ JaCoCo và đã có kết quả chấm điểm từ AI Trọng tài."
        });
      }
    } catch (error) {
      if (error.name === "AbortError") return;
      setAlert({ type: "error", text: "Lỗi thực thi Pha 3: " + error.message });
    } finally {
      if (abortControllerRef.current === controller) {
        setIsExecutingPhase3(false);
        abortControllerRef.current = null;
      }
    }
  };

  // Vòng lặp cải tiến: Quay về Pha 2 để tự tay sửa nhanh code JUnit
  const handleFeedbackToPhase2 = () => {
    abortOngoingRequest();
    setIsExecutingPhase3(false);
    setCurrentPhase(2);
    setAlert({
      type: "info",
      text: "Đã quay lại Pha 2. Mã JUnit và Checklist vẫn được giữ nguyên để bạn chỉnh sửa nhanh."
    });
  };

  // Vòng lặp cải tiến: Quay về Pha 1 để bổ sung/chỉnh sửa Checklist kiểm thử
  const handleFeedbackToPhase1 = () => {
    abortOngoingRequest();
    setIsExecutingPhase3(false);
    setCurrentPhase(1);
    setAlert({
      type: "info",
      text: "Đã quay lại Pha 1. Bạn có thể đối chiếu AI Highlight và bổ sung thêm mục Checklist để tăng độ phủ."
    });
  };

  // Tạo phiên kiểm thử mới: Hủy mọi tiến trình và trả toàn bộ dữ liệu về mặc định ban đầu
  const handleResetAll = () => {
    abortOngoingRequest();
    setIsLoading(false);
    setIsGeneratingCode(false);
    setIsExecutingPhase3(false);

    sessionStorage.removeItem("ut_javaCode");
    sessionStorage.removeItem("ut_spec");
    sessionStorage.removeItem("ut_highlightedSpec");
    sessionStorage.removeItem("ut_coverage");
    sessionStorage.removeItem("ut_scenarios");
    sessionStorage.removeItem("ut_currentPhase");
    sessionStorage.removeItem("ut_junitCode");
    sessionStorage.removeItem("ut_phase3Result");

    setJavaCode("");
    setSpec("");
    setHighlightedSpec("");
    setCoverage(80);
    setScenarios([]);
    setCurrentPhase(1);
    setJunitCode("");
    setPhase3Result(null);
    setAlert({ type: "", text: "" });
  };

  return {
    javaCode, setJavaCode,
    spec, setSpec,
    highlightedSpec, setHighlightedSpec,
    coverage, setCoverage,
    scenarios, currentPhase,
    isLoading, alert, isReviewing,
    junitCode, setJunitCode, isGeneratingCode,
    phase3Result, isExecutingPhase3,
    handleSubmit, handleScenarioChange,
    handleAddScenario, handleDeleteScenario,
    handleRejectScenario, handleApproveScenario,
    handleBackToPhase1,
    handleGenerateJUnit, handleApproveJUnitAndRun,
    handleFeedbackToPhase2, handleFeedbackToPhase1,
    handleResetAll
  };
};