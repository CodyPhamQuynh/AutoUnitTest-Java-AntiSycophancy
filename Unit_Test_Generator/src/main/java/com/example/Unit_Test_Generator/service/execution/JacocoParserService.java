package com.example.Unit_Test_Generator.service.execution;

import com.example.Unit_Test_Generator.dto.response.Phase3ResponseDTO.CoverageMetricsDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class JacocoParserService {

    private static final Logger logger = LoggerFactory.getLogger(JacocoParserService.class);

    public CoverageMetricsDTO parseCoverage(Path workspaceDir, int expectedCoverage) {
        Path jacocoXmlPath = workspaceDir.resolve("target/site/jacoco/jacoco.xml");
        if (!Files.exists(jacocoXmlPath)) {
            logger.warn("Không tìm thấy file báo cáo JaCoCo tại: {}", jacocoXmlPath);
            return new CoverageMetricsDTO(
                    0.0, 0.0, 0.0, 0.0,
                    0, 0, 0, 0,
                    expectedCoverage, false,
                    "Chưa xuất được file jacoco.xml"
            );
        }

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Tắt kiểm tra DTD bên ngoài để đọc nhanh và không bị lỗi mạng
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setFeature("http://xml.org/sax/features/validation", false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(jacocoXmlPath.toFile());
            Element reportElement = doc.getDocumentElement();

            int coveredLines = 0, missedLines = 0;
            int coveredBranches = 0, missedBranches = 0;
            int coveredInstructions = 0, missedInstructions = 0;
            int coveredMethods = 0, missedMethods = 0;

            // Chỉ lấy các thẻ <counter> trực tiếp thuộc cấp <report> (tổng hợp toàn dự án)
            NodeList children = reportElement.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                if (children.item(i) instanceof Element el && "counter".equals(el.getTagName())) {
                    String type = el.getAttribute("type");
                    int missed = Integer.parseInt(el.getAttribute("missed"));
                    int covered = Integer.parseInt(el.getAttribute("covered"));

                    switch (type) {
                        case "LINE" -> {
                            missedLines = missed;
                            coveredLines = covered;
                        }
                        case "BRANCH" -> {
                            missedBranches = missed;
                            coveredBranches = covered;
                        }
                        case "INSTRUCTION" -> {
                            missedInstructions = missed;
                            coveredInstructions = covered;
                        }
                        case "METHOD" -> {
                            missedMethods = missed;
                            coveredMethods = covered;
                        }
                    }
                }
            }

            int totalLines = coveredLines + missedLines;
            int totalBranches = coveredBranches + missedBranches;
            int totalInstructions = coveredInstructions + missedInstructions;
            int totalMethods = coveredMethods + missedMethods;

            double lineCov = totalLines > 0 ? round1((coveredLines * 100.0) / totalLines) : 100.0;
            // Nếu code gốc không có rẽ nhánh if/switch (totalBranches == 0), độ phủ nhánh mặc định bằng độ phủ dòng
            double branchCov = totalBranches > 0 ? round1((coveredBranches * 100.0) / totalBranches) : lineCov;
            double instrCov = totalInstructions > 0 ? round1((coveredInstructions * 100.0) / totalInstructions) : lineCov;
            double methodCov = totalMethods > 0 ? round1((coveredMethods * 100.0) / totalMethods) : 100.0;

            boolean meetsThreshold = lineCov >= expectedCoverage;

            // Trích xuất danh sách các dòng code bị bỏ sót hoặc nhánh bị thiếu để gợi ý cho AI ở Nhánh C
            List<String> uncoveredLineNumbers = new ArrayList<>();
            NodeList lineNodes = reportElement.getElementsByTagName("line");
            for (int i = 0; i < lineNodes.getLength(); i++) {
                Element lineEl = (Element) lineNodes.item(i);
                int mi = Integer.parseInt(lineEl.getAttribute("mi"));
                int mb = Integer.parseInt(lineEl.getAttribute("mb"));
                if (mi > 0 || mb > 0) {
                    String nr = lineEl.getAttribute("nr");
                    uncoveredLineNumbers.add("Dòng " + nr + (mb > 0 ? " (thiếu nhánh)" : ""));
                }
            }

            String uncoveredDetails = uncoveredLineNumbers.isEmpty()
                    ? "Đã phủ toàn bộ các dòng lệnh"
                    : String.join(", ", uncoveredLineNumbers);

            return new CoverageMetricsDTO(
                    lineCov, branchCov, instrCov, methodCov,
                    coveredLines, totalLines, coveredBranches, totalBranches,
                    expectedCoverage, meetsThreshold, uncoveredDetails
            );

        } catch (Exception e) {
            logger.error("Lỗi khi phân tích file jacoco.xml: ", e);
            return new CoverageMetricsDTO(
                    0.0, 0.0, 0.0, 0.0,
                    0, 0, 0, 0,
                    expectedCoverage, false,
                    "Lỗi phân tích jacoco.xml: " + e.getMessage()
            );
        }
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}