export const generateScenarios = async (javaCode, spec, expectedCoverage, signal) => {
  const payload = {
    javaCode: javaCode,
    spec: spec,
    expectedCoverage: expectedCoverage
  };

  const apiUrl = import.meta.env.VITE_API_URL || "http://localhost:8081";
  
  try {
    const response = await fetch(`${apiUrl}/api/test/generate-scenarios`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      signal
    });

    const rawText = await response.text();
    
    if (!response.ok) {
      let errorMsg = response.statusText;
      try {
        const errorJson = JSON.parse(rawText);
        if (errorJson.error) errorMsg = errorJson.error;
      } catch (e) {
        // Lỗi parse lỗi nội bộ
      }
      throw new Error(errorMsg || "Lỗi kết nối hoặc Backend từ chối.");
    }

    try {
      return JSON.parse(rawText);
    } catch (e) {
      throw new Error("Định dạng JSON trả về bị hỏng. Vui lòng thử lại.");
    }
  } catch (error) {
    if (error.name === "AbortError") {
      throw error;
    }
    if (error.message === "Failed to fetch") {
      throw new Error("Không thể kết nối đến Backend. Hãy kiểm tra Spring Boot đã chạy chưa!");
    }
    throw error;
  }
};

// --- HÀM CHO PHA 2 ---
export const generateJUnitCode = async (javaCode, scenarios, signal) => {
  // Loại bỏ cái _id dùng cho UI react đi trước khi gửi lên Backend
  const cleanedScenarios = scenarios.map(({ _id, ...rest }) => rest);

  const payload = {
    javaCode: javaCode,
    scenarios: cleanedScenarios
  };

  const apiUrl = import.meta.env.VITE_API_URL || "http://localhost:8081";
  
  try {
    const response = await fetch(`${apiUrl}/api/test/generate-junit`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      signal
    });

    const rawText = await response.text();
    
    if (!response.ok) {
      let errorMsg = response.statusText;
      try {
        const errorJson = JSON.parse(rawText);
        if (errorJson.error) errorMsg = errorJson.error;
      } catch (e) {
         // Lỗi
      }
      throw new Error(errorMsg || "Lỗi sinh mã JUnit từ Backend.");
    }

    // Kết quả trả về của API này là chuỗi code Java thuần tuý (Plain Text)
    return rawText;
  } catch (error) {
    if (error.name === "AbortError") {
      throw error;
    }
    if (error.message === "Failed to fetch") {
      throw new Error("Không thể kết nối đến Backend. Hãy kiểm tra Spring Boot đã chạy chưa!");
    }
    throw error;
  }
};

// --- HÀM MỚI CHO PHA 3: THỰC THI NGẦM, ĐO LƯỜNG JACOCO & ĐÁNH GIÁ LLM JUDGE ---
export const executePhase3 = async (javaCode, spec, expectedCoverage, scenarios, junitCode, signal) => {
  const cleanedScenarios = scenarios.map(({ _id, ...rest }) => rest);

  const payload = {
    javaCode: javaCode,
    spec: spec,
    expectedCoverage: Number(expectedCoverage) || 80,
    scenarios: cleanedScenarios,
    junitCode: junitCode
  };

  const apiUrl = import.meta.env.VITE_API_URL || "http://localhost:8081";

  try {
    const response = await fetch(`${apiUrl}/api/test/execute-phase3`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      signal
    });

    const rawText = await response.text();

    if (!response.ok) {
      let errorMsg = response.statusText;
      try {
        const errorJson = JSON.parse(rawText);
        if (errorJson.error) errorMsg = errorJson.error;
        else if (errorJson.message) errorMsg = errorJson.message;
      } catch (e) {
        if (rawText) errorMsg = rawText;
      }
      throw new Error(errorMsg || "Lỗi thực thi kiểm thử ngầm ở Pha 3.");
    }

    try {
      return JSON.parse(rawText);
    } catch (e) {
      throw new Error("Dữ liệu báo cáo Pha 3 trả về không đúng định dạng JSON.");
    }
  } catch (error) {
    if (error.name === "AbortError") {
      throw error;
    }
    if (error.message === "Failed to fetch") {
      throw new Error("Không thể kết nối đến Backend. Hãy kiểm tra Spring Boot đã chạy chưa!");
    }
    throw error;
  }
};