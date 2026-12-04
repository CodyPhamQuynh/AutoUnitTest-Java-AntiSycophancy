import React, { useState } from "react";
import "./styles/App.css"; 

import iconCody from "./assets/icon_cody.png"; 
import logoCody from "./assets/Logo_Cody.png";

import CodeEditor from "./components/Editor/CodeEditor";
import ScenarioTable from "./components/Tables/ScenarioTable";
import Phase3Dashboard from "./components/Phase3/Phase3Dashboard";
import { useTestFlow } from "./hooks/useTestFlow";

function App() {
  const {
    javaCode, setJavaCode,
    spec, setSpec,
    highlightedSpec,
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
  } = useTestFlow();

  const [showConfirmBack, setShowConfirmBack] = useState(false);
  const [showConfirmReset, setShowConfirmReset] = useState(false);

  const confirmBack = () => {
    setShowConfirmBack(false);
    handleBackToPhase1();
  };

  const hasAnyData =
    javaCode.trim() !== "" ||
    spec.trim() !== "" ||
    scenarios.length > 0 ||
    junitCode.trim() !== "" ||
    phase3Result !== null ||
    currentPhase > 1;

  const handleClickNewSession = () => {
    if (!hasAnyData && !isLoading && !isGeneratingCode && !isExecutingPhase3) {
      handleResetAll();
      return;
    }
    setShowConfirmReset(true);
  };

  const confirmResetAll = () => {
    setShowConfirmReset(false);
    handleResetAll();
  };

  const isJavaEditorDisabled =
    isReviewing || (currentPhase === 2) || (currentPhase === 3 && isExecutingPhase3);

  const getHeaderTitle = () => {
    if (currentPhase === 1) return "Pha 1: Phân tích Đặc tả AI Highlight & Tạo Checklist Kiểm thử";
    if (currentPhase === 2) return "Pha 2: Chuyển hóa Checklist & Sinh Mã Kiểm thử JUnit 5";
    return "Pha 3: Thực thi Ngầm, Đo lường JaCoCo & Đánh giá LLM Judge";
  };

  return (
    <div className="dashboard-layout">
      <aside className="sidebar">
        <div className="logo-area">
          <img 
            src={iconCody} 
            alt="UT Icon" 
            style={{ width: "60px", height: "60px", borderRadius: "10px", objectFit: "cover" }} 
          />
          <div className="logo-text">
            <h2>Test Generator</h2>
          </div>
        </div>
        
        <div className="stepper-menu">
          <div 
            className={`step-item ${currentPhase >= 1 ? "active" : ""} ${currentPhase > 1 ? "clickable" : ""}`}
            onClick={() => {
              if (currentPhase > 1) handleBackToPhase1();
            }}
            title={currentPhase > 1 ? "Nhấn để quay về Pha 1 (Sửa Checklist kiểm thử)" : ""}
          >
            <div className="step-circle">1</div>
            <div className="step-content">
              <div className="step-title">Pha 1: Checklist</div>
              <div className="step-desc">AI Highlight & Duyệt Checklist</div>
            </div>
          </div>

          <div 
            className={`step-item ${currentPhase >= 2 ? "active" : ""} ${currentPhase > 2 ? "clickable" : ""}`}
            onClick={() => {
              if (currentPhase > 2) handleFeedbackToPhase2();
            }}
            title={currentPhase > 2 ? "Nhấn để quay về Pha 2 (Sửa Code JUnit)" : ""}
          >
            <div className="step-circle">2</div>
            <div className="step-content">
              <div className="step-title">Pha 2: Sinh Code</div>
              <div className="step-desc">Sinh mã JUnit Test</div>
            </div>
          </div>

          <div className={`step-item ${currentPhase >= 3 ? "active" : ""}`}>
            <div className="step-circle">3</div>
            <div className="step-content">
              <div className="step-title">Pha 3: Thực thi</div>
              <div className="step-desc">Đo lường bằng JaCoCo</div>
            </div>
          </div>
        </div>

        {/* NÚT TẠO PHIÊN KIỂM THỬ MỚI TRÊN SIDEBAR TRÁI */}
        <div className="sidebar-actions">
          <button
            type="button"
            className="btn-new-session"
            onClick={handleClickNewSession}
          >
            <svg width="18" height="18" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
            Tạo phiên kiểm thử mới
          </button>
        </div>
      </aside>

      <main className="main-content">
        <header className="top-header">
          <div className="header-title">
            <h1>{getHeaderTitle()}</h1>
          </div>
          
          <div className="user-profile">
            <img 
              src={logoCody} 
              alt="Cody Logo" 
              style={{ height: "125px", objectFit: "contain" }} 
            />
          </div>
        </header>

        <div className="workspace">
          <form onSubmit={handleSubmit} className="input-form">
            <div className="card">
              <div className="card-title" style={{ justifyContent: "space-between" }}>
                <span style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                  <svg width="18" height="18" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
                  </svg>
                  Mã nguồn Java cần Test
                </span>
                {currentPhase === 3 && (
                  <span style={{ fontSize: "12px", color: "#2563eb", fontWeight: "500" }}>
                    (Có thể sửa lỗi logic tại đây và bấm Chạy lại Pha 3)
                  </span>
                )}
              </div>
              {React.createElement(CodeEditor, {
                value: javaCode,
                onChange: setJavaCode,
                disabled: isJavaEditorDisabled
              })}
            </div>

            <div className="card-right">
              <div className="card" style={{ marginBottom: "24px" }}>
                <div className="card-title">
                  <svg width="18" height="18" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
                  </svg>
                  Đặc tả nghiệp vụ
                </div>
                <textarea
                  value={spec}
                  onChange={(e) => setSpec(e.target.value)}
                  disabled={isReviewing || currentPhase !== 1}
                  placeholder="Ví dụ: Hàm tính toán giảm giá yêu cầu truyền vào tổng tiền..."
                  style={{ backgroundColor: (isReviewing || currentPhase !== 1) ? "#f1f5f9" : "#fafafa" }}
                />
              </div>

              <div className="card">
                <div className="card-title">Thiết lập tham số</div>
                <div style={{ marginBottom: "10px", fontSize: "13px", color: "#64748b" }}>Tỷ lệ độ phủ kỳ vọng:</div>
                <div className="coverage-control">
                  <input
                    type="range"
                    min="1"
                    max="100"
                    value={coverage}
                    onChange={(e) => setCoverage(e.target.value)}
                    disabled={isReviewing || currentPhase !== 1}
                  />
                  
                  <div style={{ 
                    display: "flex", alignItems: "center", justifyContent: "center", 
                    background: "#eff6ff", borderRadius: "8px", padding: "6px 8px", 
                    border: "1px solid #bfdbfe", minWidth: "75px" 
                  }}>
                    <input
                      type="number"
                      min="1"
                      max="100"
                      value={coverage}
                      onChange={(e) => {
                        let val = e.target.value;
                        if (val !== "") {
                          val = parseInt(val);
                          if (val > 100) val = 100;
                          if (val < 1) val = 1;
                        }
                        setCoverage(val);
                      }}
                      onBlur={() => {
                        if (coverage === "" || coverage < 1) setCoverage(80);
                      }}
                      disabled={isReviewing || currentPhase !== 1}
                      style={{
                        width: "32px", border: "none", background: "transparent",
                        color: "#3b82f6", fontWeight: "600", fontSize: "14px",
                        textAlign: "right", outline: "none", padding: "0"
                      }}
                    />
                    <span style={{ color: "#3b82f6", fontWeight: "600", fontSize: "14px", marginLeft: "2px" }}>%</span>
                  </div>
                </div>

                <button type="submit" className="submit-btn" disabled={isLoading || isReviewing || currentPhase !== 1}>
                  {isLoading ? (
                    "Đang phân tích & AI Highlight..."
                  ) : (
                    <>
                      <svg width="20" height="20" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                      </svg>
                      Phân tích Đặc tả & Tạo Checklist
                    </>
                  )}
                </button>
                
                {alert.text && currentPhase === 1 && (
                  <div style={{ 
                    marginTop: "15px", padding: "12px", borderRadius: "8px", textAlign: "center", fontSize: "13px", fontWeight: "500",
                    backgroundColor: alert.type === "error" ? "#fff1f2" : alert.type === "info" ? "#eff6ff" : "#f0fdf4",
                    color: alert.type === "error" ? "#e11d48" : alert.type === "info" ? "#1e40af" : "#166534",
                    border: `1px solid ${alert.type === "error" ? "#fecdd3" : alert.type === "info" ? "#bfdbfe" : "#bbf7d0"}`
                  }}>
                    {alert.text}
                  </div>
                )}
              </div>
            </div>
          </form>

          {/* GIAO DIỆN CHỐT CHẶN 1: 2 CỘT ĐỐI CHIẾU SONG SONG (AI HIGHLIGHT + CHECKLIST) */}
          {currentPhase === 1 && scenarios.length > 0 && (
            React.createElement(ScenarioTable, {
              scenarios: scenarios,
              spec: spec,
              highlightedSpec: highlightedSpec,
              onSpecChange: setSpec,
              onReject: handleRejectScenario,
              onApprove: handleApproveScenario,
              onScenarioChange: handleScenarioChange,
              onAddScenario: handleAddScenario,
              onDeleteScenario: handleDeleteScenario
            })
          )}

          {/* GIAO DIỆN PHA 2 & CHỐT CHẶN 2 */}
          {currentPhase === 2 && (
            <div className="card" style={{ marginTop: "24px" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", borderBottom: "1px solid #e2e8f0", paddingBottom: "15px", marginBottom: "20px", flexWrap: "wrap", gap: "12px" }}>
                <div className="card-title" style={{ margin: 0 }}>
                  <svg width="20" height="20" fill="none" stroke="#2563eb" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4" />
                  </svg>
                  Mã nguồn JUnit (Phân rã tự động từ Checklist)
                </div>
                
                {!junitCode && (
                  <div style={{ display: "flex", alignItems: "center", gap: "10px", flexWrap: "wrap" }}>
                    <button
                      type="button"
                      onClick={handleBackToPhase1}
                      style={{
                        padding: "10px 16px", backgroundColor: "#ffffff", color: "#475569",
                        border: "1px solid #cbd5e1", borderRadius: "6px", cursor: "pointer", fontWeight: "600",
                        display: "inline-flex", alignItems: "center", gap: "6px"
                      }}
                    >
                      ← Quay lại Pha 1 (Sửa Checklist)
                    </button>

                    <button 
                      type="button"
                      onClick={handleGenerateJUnit}
                      disabled={isGeneratingCode}
                      style={{
                        padding: "10px 20px", backgroundColor: "#3b82f6", color: "white", 
                        border: "none", borderRadius: "6px", cursor: isGeneratingCode ? "not-allowed" : "pointer", fontWeight: "600",
                        display: "inline-flex", alignItems: "center", gap: "8px",
                        opacity: isGeneratingCode ? 0.7 : 1
                      }}
                    >
                      {isGeneratingCode ? "Đang viết code..." : (
                        <>
                          <svg width="18" height="18" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                          </svg>
                          Kích hoạt AI Sinh Code Test
                        </>
                      )}
                    </button>
                  </div>
                )}
              </div>

              {alert.text && currentPhase === 2 && (
                <div style={{ 
                  marginBottom: "20px", padding: "12px", borderRadius: "8px", fontSize: "14px", fontWeight: "500",
                  backgroundColor: alert.type === "error" ? "#fff1f2" : alert.type === "info" ? "#eff6ff" : "#f0fdf4",
                  color: alert.type === "error" ? "#e11d48" : alert.type === "info" ? "#1e40af" : "#166534",
                  border: `1px solid ${alert.type === "error" ? "#fecdd3" : alert.type === "info" ? "#bfdbfe" : "#bbf7d0"}`
                }}>
                  {alert.text}
                </div>
              )}

              {junitCode && (
                <>
                  {React.createElement(CodeEditor, {
                    value: junitCode,
                    onChange: setJunitCode,
                    disabled: false
                  })}
                  
                  {/* CHỐT CHẶN 2 */}
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: "20px", padding: "15px", backgroundColor: "#f8fafc", borderRadius: "8px", border: "1px dashed #cbd5e1", flexWrap: "wrap", gap: "12px" }}>
                    <div>
                      <h4 style={{ color: "#334155", margin: "0 0 5px 0" }}>Kiểm duyệt Mã nguồn JUnit (Chốt chặn 2)</h4>
                      <p style={{ color: "#64748b", margin: 0, fontSize: "13px" }}>Bạn có thể chỉnh sửa code ở trên. Khi đã chắc chắn, ấn Đồng ý để hệ thống chạy ngầm.</p>
                    </div>
                    
                    <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
                      <button 
                        type="button"
                        onClick={() => setShowConfirmBack(true)}
                        style={{ padding: "8px 16px", backgroundColor: "white", color: "#64748b", border: "1px solid #cbd5e1", borderRadius: "6px", cursor: "pointer", fontWeight: "500" }}
                      >
                        Hủy & Quay lại Pha 1
                      </button>
                      
                      <button 
                        type="button"
                        onClick={handleGenerateJUnit}
                        disabled={isGeneratingCode}
                        style={{ padding: "8px 16px", backgroundColor: "#fef08a", color: "#854d0e", border: "1px solid #fde047", borderRadius: "6px", cursor: "pointer", fontWeight: "600" }}
                      >
                        {isGeneratingCode ? "Đang tinh chỉnh..." : "AI Tinh chỉnh lại"}
                      </button>
                      
                      <button 
                        type="button"
                        onClick={handleApproveJUnitAndRun}
                        style={{ padding: "8px 16px", backgroundColor: "#22c55e", color: "white", border: "none", borderRadius: "6px", cursor: "pointer", fontWeight: "600" }}
                      >
                        Chốt Code & Chạy Ngầm (Pha 3)
                      </button>
                    </div>
                  </div>
                </>
              )}
            </div>
          )}

          {/* GIAO DIỆN PHA 3 HOÀN CHỈNH */}
          {currentPhase === 3 && (
            <>
              {alert.text && (
                <div style={{ 
                  marginTop: "24px", padding: "14px 18px", borderRadius: "10px", fontSize: "14px", fontWeight: "600",
                  backgroundColor: alert.type === "error" ? "#fff1f2" : alert.type === "info" ? "#eff6ff" : "#f0fdf4",
                  color: alert.type === "error" ? "#e11d48" : alert.type === "info" ? "#1e40af" : "#166534",
                  border: `1px solid ${alert.type === "error" ? "#fecdd3" : alert.type === "info" ? "#bfdbfe" : "#bbf7d0"}`
                }}>
                  {alert.text}
                </div>
              )}

              {React.createElement(Phase3Dashboard, {
                phase3Result: phase3Result,
                isExecutingPhase3: isExecutingPhase3,
                expectedCoverage: coverage,
                junitCode: junitCode,
                scenarios: scenarios,
                onReRunPhase3: handleApproveJUnitAndRun,
                onFeedbackToPhase2: handleFeedbackToPhase2,
                onFeedbackToPhase1: handleFeedbackToPhase1
              })}
            </>
          )}

          {/* CUSTOM MODAL XÁC NHẬN QUAY LẠI PHA 1 */}
          {showConfirmBack && (
            <div className="modal-overlay">
              <div className="modal-content">
                <div className="modal-icon">
                  <svg width="28" height="28" fill="none" stroke="#ef4444" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
                  </svg>
                </div>
                <h3>Xác nhận quay lại</h3>
                <p>Bạn có chắc chắn muốn quay lại Pha 1 để chỉnh sửa Checklist kiểm thử?</p>
                <div className="modal-actions">
                  <button className="btn-cancel" onClick={() => setShowConfirmBack(false)}>Hủy</button>
                  <button className="btn-confirm-delete" onClick={confirmBack}>Đồng ý quay lại</button>
                </div>
              </div>
            </div>
          )}

          {/* CUSTOM MODAL XÁC NHẬN TẠO PHIÊN KIỂM THỬ MỚI */}
          {showConfirmReset && (
            <div className="modal-overlay">
              <div className="modal-content">
                <div className="modal-icon">
                  <svg width="28" height="28" fill="none" stroke="#ef4444" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
                  </svg>
                </div>
                <h3>Tạo phiên kiểm thử mới</h3>
                <p>
                  Toàn bộ dữ liệu hiện tại (Mã nguồn, Đặc tả, Checklist và Kết quả) sẽ bị xóa để trở về trạng thái mặc định ban đầu. Bạn có chắc chắn không?
                </p>
                <div className="modal-actions">
                  <button className="btn-cancel" onClick={() => setShowConfirmReset(false)}>Hủy</button>
                  <button className="btn-confirm-delete" onClick={confirmResetAll}>Làm mới toàn bộ</button>
                </div>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}

export default App;