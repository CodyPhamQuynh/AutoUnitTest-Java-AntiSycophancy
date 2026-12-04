import React, { useState, useMemo, useRef, useEffect } from 'react';

// Hàm escape ký tự HTML an toàn
const escapeHtml = (unsafeText) => {
  if (!unsafeText) return '';
  return String(unsafeText)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
};

// Hàm escape chuỗi dùng trong RegExp
const escapeRegExp = (str) => {
  if (!str) return '';
  return String(str).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
};

// Component Textarea tự động giãn chiều cao theo nội dung (Không sinh thanh cuộn dọc gây chật cột)
const AutoResizeTextarea = ({ value, onChange, placeholder, className }) => {
  const textareaRef = useRef(null);

  const adjustHeight = () => {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${Math.max(46, el.scrollHeight)}px`;
  };

  useEffect(() => {
    adjustHeight();
  }, [value]);

  useEffect(() => {
    const el = textareaRef.current;
    if (!el || typeof ResizeObserver === 'undefined') return;
    let prevWidth = el.clientWidth;
    const observer = new ResizeObserver(() => {
      if (el.clientWidth !== prevWidth) {
        prevWidth = el.clientWidth;
        adjustHeight();
      }
    });
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  return (
    <textarea
      ref={textareaRef}
      value={value}
      onChange={onChange}
      placeholder={placeholder}
      className={className}
      rows={1}
    />
  );
};

// Tìm tất cả các khoảng vị trí [start, end] của câu quy tắc (source_context) trên văn bản gốc
const findContextRangesInRawSpec = (specText, rawContext, fallbackText = '') => {
  if (!specText) return [];
  const ranges = [];

  const searchSingleSegment = (segment) => {
    const cleanSeg = String(segment || '').trim();
    if (cleanSeg.length < 4) return [];
    const found = [];

    // Tầng 1: Khớp chuỗi con trực tiếp (không phân biệt hoa thường)
    const lowerSpec = specText.toLowerCase();
    const lowerSeg = cleanSeg.toLowerCase();
    let idx = lowerSpec.indexOf(lowerSeg);
    if (idx !== -1) {
      while (idx !== -1) {
        found.push({ start: idx, end: idx + cleanSeg.length });
        idx = lowerSpec.indexOf(lowerSeg, idx + cleanSeg.length);
      }
      return found;
    }

    // Tầng 2: Khớp linh hoạt theo chuỗi từ khóa Unicode
    const words = cleanSeg.match(/[\p{L}\p{N}_]+/gu) || [];
    if (words.length >= 2) {
      const pattern = words.map((w) => escapeRegExp(w)).join('[^\\p{L}\\p{N}_]+');
      try {
        const regex = new RegExp(pattern, 'giu');
        let match;
        while ((match = regex.exec(specText)) !== null) {
          found.push({ start: match.index, end: match.index + match[0].length });
          if (match.index === regex.lastIndex) regex.lastIndex++;
        }
        if (found.length > 0) return found;
      } catch (e) {
        // Bỏ qua nếu regex lỗi
      }
    }

    // Tầng 3: Cửa sổ trượt (Sliding Window) nếu AI viết tóm tắt hoặc lược bớt từ ở giữa câu
    if (words.length >= 5) {
      const windowSize = Math.min(5, Math.floor(words.length * 0.65));
      const headWords = words.slice(0, windowSize);
      const tailWords = words.slice(-windowSize);
      [headWords, tailWords].forEach((chunk) => {
        const chunkPattern = chunk.map((w) => escapeRegExp(w)).join('[^\\p{L}\\p{N}_]+');
        try {
          const regex = new RegExp(chunkPattern, 'giu');
          let match;
          while ((match = regex.exec(specText)) !== null) {
            found.push({ start: match.index, end: match.index + match[0].length });
            if (match.index === regex.lastIndex) regex.lastIndex++;
          }
        } catch (e) {
          // Bỏ qua
        }
      });
    }

    return found;
  };

  const segments = String(rawContext || '')
    .split(/(?:\.{2,}|…|\r?\n)+/)
    .map((s) => s.trim())
    .filter((s) => s.length >= 4);

  segments.forEach((seg) => {
    const segRanges = searchSingleSegment(seg);
    ranges.push(...segRanges);
  });

  // Tầng 4 (Fallback): Nếu dòng mới thêm tay hoặc source_context trống, dò theo câu chứa từ khóa trong fallbackText
  if (ranges.length === 0 && fallbackText) {
    const keyTokens = String(fallbackText).match(/(?:[A-Za-z_][A-Za-z0-9_]{2,}|\d+(?:[.,]\d+)+)/g) || [];
    keyTokens.forEach((token) => {
      try {
        const regex = new RegExp(escapeRegExp(token), 'giu');
        let match;
        while ((match = regex.exec(specText)) !== null) {
          let lineStart = specText.lastIndexOf('\n', match.index);
          lineStart = lineStart === -1 ? 0 : lineStart + 1;
          let lineEnd = specText.indexOf('\n', match.index + match[0].length);
          lineEnd = lineEnd === -1 ? specText.length : lineEnd;
          ranges.push({ start: lineStart, end: lineEnd });
          break;
        }
      } catch (e) {
        // Bỏ qua
      }
    });
  }

  return ranges;
};

// Gộp các khoảng vị trí bị chồng lấp
const mergeIntervals = (intervals) => {
  if (!intervals || intervals.length === 0) return [];
  const sorted = [...intervals].sort((a, b) => a.start - b.start || b.end - a.end);
  const merged = [{ ...sorted[0] }];
  for (let i = 1; i < sorted.length; i++) {
    const current = sorted[i];
    const last = merged[merged.length - 1];
    if (current.start < last.end) {
      if (current.end > last.end) {
        last.end = current.end;
      }
    } else {
      merged.push({ ...current });
    }
  }
  return merged;
};

// Chỉ tô sáng câu quy tắc khi có Rê chuột (Hover) hoặc Click chọn cố định (Locked)
const buildHighlightedSpecHtml = (specText, activeItem, activeIndex, isLocked) => {
  if (!specText) return '';

  if (!activeItem || activeIndex === null) {
    return escapeHtml(specText);
  }

  const fallbackText = `${activeItem.scenario_name || ''} ${activeItem.input_data || ''} ${activeItem.expected_output || ''}`;
  const rawRanges = findContextRangesInRawSpec(specText, activeItem.source_context, fallbackText);
  const mergedRanges = mergeIntervals(rawRanges);

  if (mergedRanges.length === 0) {
    return escapeHtml(specText);
  }

  let resultHtml = '';
  let cursor = 0;
  const focusClass = isLocked ? 'ai-hl-active-focus ai-hl-locked' : 'ai-hl-active-focus';

  mergedRanges.forEach((range, idx) => {
    if (range.start > cursor) {
      resultHtml += escapeHtml(specText.slice(cursor, range.start));
    }
    const matchedText = escapeHtml(specText.slice(range.start, range.end));
    const badgeHtml = idx === 0
      ? `<span class="ai-hl-focus-badge">${isLocked ? '📌 ' : ''}#${activeIndex + 1}</span>`
      : '';
    resultHtml += `<mark class="${focusClass}" data-focus-target="${idx === 0 ? 'true' : 'false'}">${badgeHtml}${matchedText}</mark>`;
    cursor = range.end;
  });

  if (cursor < specText.length) {
    resultHtml += escapeHtml(specText.slice(cursor));
  }

  return resultHtml;
};

const ScenarioTable = ({
  scenarios,
  spec = '',
  onSpecChange,
  onReject,
  onApprove,
  onScenarioChange,
  onAddScenario,
  onDeleteScenario
}) => {
  const [deletingIndex, setDeletingIndex] = useState(null);
  const [isEditingRawSpec, setIsEditingRawSpec] = useState(false);

  // Chế độ hiển thị: 'table' (Bảng tự giãn dòng) hoặc 'card' (Thẻ ngang siêu rộng)
  const [viewMode, setViewMode] = useState('table');
  // Tùy chọn mở rộng tối đa bề ngang cột Checklist
  const [isWideChecklist, setIsWideChecklist] = useState(false);

  // Quản lý trạng thái Rê chuột (Hover) và Click chọn cố định (Locked)
  const [hoveredIndex, setHoveredIndex] = useState(null);
  const [clickedIndex, setClickedIndex] = useState(null);

  const specContentRef = useRef(null);

  const getBadgeClass = (flowType) => {
    if (!flowType) return 'badge-green';
    const typeStr = String(flowType).toLowerCase();
    if (typeStr.includes('ngoại lệ')) return 'badge-red';
    if (typeStr.includes('giá trị biên') || typeStr.includes('biên')) return 'badge-warning';
    if (typeStr.includes('tổ hợp') || typeStr.includes('chéo')) return 'badge-primary';
    return 'badge-green';
  };

  const stats = useMemo(() => {
    const counts = { total: scenarios.length, main: 0, boundary: 0, exception: 0, combo: 0 };
    scenarios.forEach((s) => {
      const f = String(s.flow_type || '').toLowerCase();
      if (f.includes('ngoại lệ')) counts.exception += 1;
      else if (f.includes('biên')) counts.boundary += 1;
      else if (f.includes('tổ hợp') || f.includes('chéo')) counts.combo += 1;
      else counts.main += 1;
    });
    return counts;
  }, [scenarios]);

  // ƯU TIÊN TUYỆT ĐỐI CHO CLICK CHỌN CỐ ĐỊNH (clickedIndex)
  const isLocked = clickedIndex !== null;
  const activeChecklistIndex = isLocked ? clickedIndex : hoveredIndex;
  const activeChecklistItem = activeChecklistIndex !== null ? scenarios[activeChecklistIndex] : null;

  const highlightedHtml = useMemo(
    () => buildHighlightedSpecHtml(spec, activeChecklistItem, activeChecklistIndex, isLocked),
    [spec, activeChecklistItem, activeChecklistIndex, isLocked]
  );

  // Tự động cuộn mượt khung Đặc tả bên trái đến đúng câu được Highlight
  useEffect(() => {
    if (activeChecklistIndex !== null && specContentRef.current) {
      const container = specContentRef.current;
      const targetEl = container.querySelector('[data-focus-target="true"]');
      if (targetEl) {
        const containerRect = container.getBoundingClientRect();
        const targetRect = targetEl.getBoundingClientRect();
        const currentScrollTop = container.scrollTop;
        const targetOffsetTop = targetRect.top - containerRect.top + currentScrollTop;
        const desiredScrollTop = Math.max(
          0,
          targetOffsetTop - container.clientHeight / 2 + targetRect.height / 2
        );
        container.scrollTo({
          top: desiredScrollTop,
          behavior: 'smooth'
        });
      }
    }
  }, [activeChecklistIndex]);

  const confirmDelete = () => {
    if (deletingIndex !== null) {
      onDeleteScenario(deletingIndex);
      if (clickedIndex === deletingIndex) setClickedIndex(null);
      else if (clickedIndex !== null && deletingIndex < clickedIndex) setClickedIndex(clickedIndex - 1);
      if (hoveredIndex === deletingIndex) setHoveredIndex(null);
      setDeletingIndex(null);
    }
  };

  const cancelDelete = () => {
    setDeletingIndex(null);
  };

  // Click vào dòng để Chọn cố định (Lock) hoặc Bỏ chọn (Unlock)
  const handleRowClick = (index) => {
    setClickedIndex((prev) => (prev === index ? null : index));
  };

  // Render hộp chọn Phân loại luồng cho phép tự động xuống dòng 2 hàng gọn gàng
  const renderWrappingFlowSelect = (index, currentFlowType) => (
    <div
      className="flow-select-wrapper"
      onClick={(e) => e.stopPropagation()}
      title="Nhấn để đổi phân loại luồng kiểm thử"
    >
      <div className={`badge badge-multiline ${getBadgeClass(currentFlowType)}`}>
        <span className="badge-multiline-text">{currentFlowType}</span>
        <span className="flow-select-caret">▾</span>
      </div>
      <select
        className="flow-native-select"
        value={currentFlowType}
        onChange={(e) => onScenarioChange(index, 'flow_type', e.target.value)}
      >
        <option value="Luồng chính">Luồng chính</option>
        <option value="Ngoại lệ">Ngoại lệ</option>
        <option value="Giá trị biên">Giá trị biên</option>
        <option value="Tổ hợp điều kiện chéo">Tổ hợp điều kiện chéo</option>
      </select>
    </div>
  );

  return (
    <div className="scenarios-container">
      {/* HEADER CHỐT CHẶN 1 */}
      <div className="checkpoint1-header">
        <div>
          <h2>Chốt chặn 1: Đối chiếu Đặc tả AI Highlight & Duyệt Checklist Kiểm thử Phác thảo</h2>
          <p className="checkpoint1-subtitle">
            Màn hình đối chiếu song song (Side-by-Side): <strong>Rê chuột (Hover)</strong> vào Checklist bên phải để dò nhanh câu đặc tả, hoặc <strong>Click chuột</strong> vào một dòng Checklist để <strong>chọn cố định (khóa)</strong> câu đặc tả đó khi cần dò kỹ.
          </p>
        </div>

        <div className="checkpoint1-stats-bar">
          <span className="stat-Chip stat-chip-total">Tổng: {stats.total} mục</span>
          <span className="stat-Chip stat-chip-main">Luồng chính: {stats.main}</span>
          <span className="stat-Chip stat-chip-boundary">Giá trị biên: {stats.boundary}</span>
          <span className="stat-Chip stat-chip-exception">Ngoại lệ: {stats.exception}</span>
          <span className="stat-Chip stat-chip-combo">Tổ hợp chéo: {stats.combo}</span>
        </div>
      </div>

      {/* BỐ CỤC 2 CỘT SONG SONG (SIDE-BY-SIDE) */}
      <div className={`checkpoint1-side-by-side ${isWideChecklist ? 'wide-checklist-mode' : ''}`}>
        {/* CỘT TRÁI: VĂN BẢN ĐẶC TẢ NGHIỆP VỤ */}
        <div className="spec-highlight-panel">
          <div className="panel-header-bar">
            <div className="panel-title-group">
              <svg width="18" height="18" fill="none" stroke="#2563eb" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
              </svg>
              <h3>Tài liệu Đặc tả Nghiệp vụ (AI Highlight)</h3>
            </div>

            <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
              {isLocked && (
                <button
                  type="button"
                  className="btn-unlock-focus"
                  onClick={() => setClickedIndex(null)}
                  title="Bỏ chọn cố định để quay về chế độ rê chuột dò nhanh"
                >
                  ✕ Bỏ cố định (#{clickedIndex + 1})
                </button>
              )}
              {onSpecChange && (
                <button
                  type="button"
                  className="btn-toggle-spec-mode"
                  onClick={() => setIsEditingRawSpec(!isEditingRawSpec)}
                >
                  {isEditingRawSpec ? '✨ Chế độ Đối chiếu' : '✏️ Sửa văn bản gốc'}
                </button>
              )}
            </div>
          </div>

          {/* THANH TRẠNG THÁI ĐỐI CHIẾU */}
          <div className="highlight-status-bar">
            {isLocked ? (
              <div className="hl-status-locked">
                <span>
                  📌 <strong>Đang chọn cố định mục Checklist #{clickedIndex + 1}</strong> ({activeChecklistItem?.flow_type || 'Luồng chính'}) — Bạn có thể thoải mái di chuột và đọc kỹ đặc tả.
                </span>
              </div>
            ) : hoveredIndex !== null ? (
              <div className="hl-status-hover">
                <span>
                  🔍 <strong>Đang dò nhanh mục Checklist #{hoveredIndex + 1}</strong> ({activeChecklistItem?.flow_type || 'Luồng chính'}) — <em>Click chuột vào dòng này nếu muốn cố định highlight.</em>
                </span>
              </div>
            ) : (
              <div className="hl-status-idle">
                <span>
                  📄 <strong>Văn bản gốc sạch:</strong> Rê chuột vào một mục Checklist bên phải để tô sáng câu quy tắc tương ứng, hoặc Click vào dòng để khóa cố định.
                </span>
              </div>
            )}
          </div>

          {/* NỘI DUNG VĂN BẢN ĐẶC TẢ */}
          {isEditingRawSpec ? (
            <textarea
              className="raw-spec-editor"
              value={spec}
              onChange={(e) => onSpecChange && onSpecChange(e.target.value)}
              placeholder="Nhập hoặc chỉnh sửa văn bản đặc tả nghiệp vụ..."
            />
          ) : (
            <div
              ref={specContentRef}
              className="spec-highlighted-content"
              dangerouslySetInnerHTML={{ __html: highlightedHtml }}
            />
          )}

          <div className="spec-highlight-footer">
            {isLocked ? (
              <span className="active-focus-hint" style={{ color: '#047857' }}>
                📌 Đang cố định mục <strong>#{clickedIndex + 1}</strong>. Click lại vào dòng <strong>#{clickedIndex + 1}</strong> (hoặc bấm nút "Bỏ cố định") để mở khóa, hoặc click sang dòng khác để đổi mục.
              </span>
            ) : hoveredIndex !== null ? (
              <span className="active-focus-hint">
                🔍 Đang xem câu quy tắc của mục <strong>#{hoveredIndex + 1}</strong>. Click chuột vào dòng để giữ cố định.
              </span>
            ) : (
              <span>
                💡 Mẹo: Khi không rê chuột hoặc chọn dòng, văn bản giữ nguyên định dạng gốc giúp bạn đọc tổng quan không bị rối mắt.
              </span>
            )}
          </div>
        </div>

        {/* CỘT PHẢI: DANH SÁCH CHECKLIST KIỂM THỬ PHÁC THẢO */}
        <div className="checklist-table-panel">
          <div className="panel-header-bar">
            <div className="panel-title-group">
              <svg width="18" height="18" fill="none" stroke="#10b981" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4" />
              </svg>
              <h3>Danh sách Checklist ({stats.total} hạng mục)</h3>
            </div>

            <div className="checklist-toolbar-actions">
              <button
                type="button"
                className={`btn-layout-tool ${isWideChecklist ? 'active' : ''}`}
                onClick={() => setIsWideChecklist(!isWideChecklist)}
                title="Mở rộng thêm chiều ngang cho khung Checklist"
              >
                {isWideChecklist ? '⇔ Khung chuẩn' : '⇔ Mở rộng bảng'}
              </button>

              <button
                type="button"
                className={`btn-layout-tool ${viewMode === 'card' ? 'active' : ''}`}
                onClick={() => setViewMode(viewMode === 'table' ? 'card' : 'table')}
                title="Chuyển đổi giữa Chế độ Bảng và Chế độ Thẻ ngang siêu rộng"
              >
                {viewMode === 'table' ? '▤ Dạng Thẻ ngang' : '☷ Dạng Bảng'}
              </button>

              <button
                type="button"
                className="btn-add-checklist-inline"
                onClick={(e) => {
                  e.stopPropagation();
                  onAddScenario();
                }}
                title="Thêm một mục kiểm tra mới vào Checklist"
              >
                + Thêm mục
              </button>
            </div>
          </div>

          <div className="checklist-table-scroll">
            {viewMode === 'table' ? (
              /* CHẾ ĐỘ 1: BẢNG TỰ GIÃN CHIỀU CAO (KHÔNG CÓ THANH CUỘN TRONG Ô, LOẠI LUỒNG TỰ XUỐNG DÒNG) */
              <table className="scenario-table">
                <colgroup>
                  <col style={{ width: '44px' }} />
                  <col style={{ width: '28%' }} />
                  <col style={{ width: '28%' }} />
                  <col style={{ width: '28%' }} />
                  <col style={{ width: '92px' }} />
                  <col style={{ width: '36px' }} />
                </colgroup>
                <thead>
                  <tr>
                    <th style={{ textAlign: 'center' }}>STT</th>
                    <th>Hạng mục Checklist (Mục tiêu)</th>
                    <th>Điều kiện & Dữ liệu phác thảo</th>
                    <th>Định hướng kiểm chứng (Assertion)</th>
                    <th style={{ textAlign: 'center' }}>Phân loại</th>
                    <th style={{ textAlign: 'center' }}>Xóa</th>
                  </tr>
                </thead>
                <tbody>
                  {scenarios.map((scenario, index) => {
                    const currentFlowType = scenario.flow_type || (scenario.is_edge_case ? 'Ngoại lệ' : 'Luồng chính');

                    const isRowLocked = clickedIndex === index;
                    const isRowHovered = hoveredIndex === index;
                    const rowClass = isRowLocked
                      ? 'checklist-row-clicked'
                      : isRowHovered
                      ? 'checklist-row-hovered'
                      : '';

                    return (
                      <tr
                        key={scenario._id || index}
                        className={`checklist-row ${rowClass}`}
                        onClick={() => handleRowClick(index)}
                        onMouseEnter={() => setHoveredIndex(index)}
                        onMouseLeave={() => setHoveredIndex(null)}
                        style={{ cursor: 'pointer' }}
                        title={
                          isRowLocked
                            ? `Đang khóa cố định mục #${index + 1} (Click lại để bỏ khóa)`
                            : `Click vào bất kỳ đâu trên dòng để khóa cố định đối chiếu mục #${index + 1}`
                        }
                      >
                        <td style={{ textAlign: 'center', verticalAlign: 'top', paddingTop: '12px' }}>
                          <span className={`checklist-stt ${isRowLocked ? 'stt-locked' : ''}`}>
                            {isRowLocked ? `📌#${index + 1}` : `#${index + 1}`}
                          </span>
                        </td>
                        <td>
                          <AutoResizeTextarea
                            value={scenario.scenario_name || ''}
                            onChange={(e) => onScenarioChange(index, 'scenario_name', e.target.value)}
                            className="checklist-cell-input"
                            placeholder="Nhập hạng mục..."
                          />
                        </td>
                        <td>
                          <AutoResizeTextarea
                            value={scenario.input_data || ''}
                            onChange={(e) => onScenarioChange(index, 'input_data', e.target.value)}
                            className="checklist-cell-input"
                            placeholder="Điều kiện đầu vào..."
                          />
                        </td>
                        <td>
                          <AutoResizeTextarea
                            value={scenario.expected_output || ''}
                            onChange={(e) => onScenarioChange(index, 'expected_output', e.target.value)}
                            className="checklist-cell-input"
                            placeholder="Trạng thái kiểm chứng..."
                          />
                        </td>
                        <td style={{ textAlign: 'center', verticalAlign: 'top', paddingTop: '8px' }}>
                          {renderWrappingFlowSelect(index, currentFlowType)}
                        </td>
                        <td style={{ textAlign: 'center', verticalAlign: 'top', paddingTop: '10px' }}>
                          <button
                            type="button"
                            className="btn-delete-row"
                            onClick={(e) => {
                              e.stopPropagation();
                              setDeletingIndex(index);
                            }}
                            title="Xóa mục Checklist này"
                          >
                            <svg width="16" height="16" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                            </svg>
                          </button>
                        </td>
                      </tr>
                    );
                  })}

                  <tr>
                    <td colSpan="6" style={{ textAlign: 'center', padding: '12px' }}>
                      <button
                        type="button"
                        className="btn-add-scenario"
                        onClick={onAddScenario}
                        title="Thêm mục Checklist kiểm thử mới"
                      >
                        <svg width="20" height="20" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
                        </svg>
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            ) : (
              /* CHẾ ĐỘ 2: DẠNG THẺ NGANG SIÊU RỘNG (MỖI MỤC LÀ 1 CARD RỘNG TOÀN KHUNG, KHÔNG BAO GIỜ BỊ HẸP CHỮ) */
              <div className="checklist-cards-list">
                {scenarios.map((scenario, index) => {
                  const currentFlowType = scenario.flow_type || (scenario.is_edge_case ? 'Ngoại lệ' : 'Luồng chính');
                  const isRowLocked = clickedIndex === index;
                  const isRowHovered = hoveredIndex === index;
                  const cardClass = isRowLocked
                    ? 'checklist-card-item card-clicked'
                    : isRowHovered
                    ? 'checklist-card-item card-hovered'
                    : 'checklist-card-item';

                  return (
                    <div
                      key={scenario._id || index}
                      className={cardClass}
                      onClick={() => handleRowClick(index)}
                      onMouseEnter={() => setHoveredIndex(index)}
                      onMouseLeave={() => setHoveredIndex(null)}
                    >
                      <div className="checklist-card-top">
                        <span className={`checklist-stt ${isRowLocked ? 'stt-locked' : ''}`}>
                          {isRowLocked ? `📌 #${index + 1}` : `#${index + 1}`}
                        </span>
                        <div className="checklist-card-title-box">
                          <AutoResizeTextarea
                            value={scenario.scenario_name || ''}
                            onChange={(e) => onScenarioChange(index, 'scenario_name', e.target.value)}
                            className="checklist-cell-input card-title-input"
                            placeholder="Hạng mục Checklist (Mục tiêu kiểm tra)..."
                          />
                        </div>
                        {renderWrappingFlowSelect(index, currentFlowType)}
                        <button
                          type="button"
                          className="btn-delete-row"
                          onClick={(e) => {
                            e.stopPropagation();
                            setDeletingIndex(index);
                          }}
                          title="Xóa mục Checklist này"
                        >
                          <svg width="16" height="16" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                          </svg>
                        </button>
                      </div>

                      <div className="checklist-card-body">
                        <div className="checklist-card-field">
                          <label>Điều kiện & Dữ liệu phác thảo</label>
                          <AutoResizeTextarea
                            value={scenario.input_data || ''}
                            onChange={(e) => onScenarioChange(index, 'input_data', e.target.value)}
                            className="checklist-cell-input"
                            placeholder="Điều kiện đầu vào..."
                          />
                        </div>
                        <div className="checklist-card-field">
                          <label>Định hướng kiểm chứng (Assertion)</label>
                          <AutoResizeTextarea
                            value={scenario.expected_output || ''}
                            onChange={(e) => onScenarioChange(index, 'expected_output', e.target.value)}
                            className="checklist-cell-input"
                            placeholder="Trạng thái kiểm chứng..."
                          />
                        </div>
                      </div>
                    </div>
                  );
                })}

                <div style={{ textAlign: 'center', padding: '10px' }}>
                  <button
                    type="button"
                    className="btn-add-scenario"
                    onClick={onAddScenario}
                    title="Thêm mục Checklist kiểm thử mới"
                  >
                    <svg width="20" height="20" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
                    </svg>
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* NÚT HÀNH ĐỘNG CHỐT CHẶN 1 */}
      <div className="action-buttons">
        <button type="button" className="btn-reject" onClick={onReject}>
          Không đồng ý (Phân tích lại)
        </button>
        <button type="button" className="btn-approve" onClick={onApprove}>
          Đồng ý (Chốt Checklist chuyển sang Pha 2)
        </button>
      </div>

      {/* --- CUSTOM MODAL XÁC NHẬN XÓA --- */}
      {deletingIndex !== null && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-icon">
              <svg width="28" height="28" fill="none" stroke="#ef4444" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
              </svg>
            </div>
            <h3>Xác nhận xóa</h3>
            <p>Bạn có chắc chắn muốn xóa mục Checklist kiểm thử này? Hành động này không thể hoàn tác.</p>
            <div className="modal-actions">
              <button type="button" className="btn-cancel" onClick={cancelDelete}>Hủy</button>
              <button type="button" className="btn-confirm-delete" onClick={confirmDelete}>Xóa mục này</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default ScenarioTable;