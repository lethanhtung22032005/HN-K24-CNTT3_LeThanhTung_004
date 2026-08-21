package org.example.hackathon_de04.tools;

import lombok.RequiredArgsConstructor;
import org.example.hackathon_de04.model.entity.Pitch;
import org.example.hackathon_de04.model.entity.PitchType;
import org.example.hackathon_de04.repository.PitchRepository;
import org.example.hackathon_de04.repository.PitchTypeRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PitchSearchTool {

    private final PitchRepository pitchRepository;
    private final PitchTypeRepository pitchTypeRepository;
    private final VectorStore vectorStore;

    @Tool(name = "searchPitchByName", description = """
            Tìm kiếm sân bóng theo TÊN hoặc từ khóa cụ thể của sân.
            CHỈ gọi tool này khi khách hàng nêu rõ tên sân (ví dụ: "Sân 5 người", "Sân 7 người", "GoalZone 1", ...).
            Trả về danh sách sân khớp kèm: tên sân, giá, số giờ còn trống (lấy trực tiếp từ dữ liệu sân), loại sân.
            """)
    public String searchPitchByName(
            @ToolParam(description = "Tên hoặc từ khóa tìm kiếm sân, ví dụ: 'Sân 5 người', 'Sân 7 người'", required = true) String keyword) {
        List<Pitch> pitches = pitchRepository.findByNameContainingIgnoreCase(keyword.trim());
        return formatPitches(pitches);
    }

    @Tool(name = "searchPitchByType", description = """
            Tìm kiếm danh sách sân bóng theo LOẠI SÂN (ví dụ: "5 người", "7 người").
            Gọi tool này khi câu hỏi mang tính chung chung theo loại sân, không nêu tên sân cụ thể
            (ví dụ: "Khu thể thao có những loại sân nào?", "Còn sân 5 người không?").
            Trả về từng sân thuộc loại đó kèm: tên sân, giá, số giờ còn trống, loại sân.
            """)
    public String searchPitchByType(
            @ToolParam(description = "Tên loại sân, ví dụ: '5 người', '7 người'", required = true) String pitchTypeName) {
        List<PitchType> types = pitchTypeRepository.findByNameContainingIgnoreCase(pitchTypeName.trim());
        if (types.isEmpty()) {
            return "Không tìm thấy loại sân nào khớp với '" + pitchTypeName + "'.";
        }
        StringBuilder result = new StringBuilder();
        for (PitchType type : types) {
            List<Pitch> pitches = pitchRepository.findByPitchType_NameContainingIgnoreCase(type.getName());
            result.append("Loại sân: ").append(type.getName()).append("\n");
            result.append(formatPitches(pitches));
            result.append("\n");
        }
        return result.toString().trim();
    }

    @Tool(name = "getSportsComplexInfo", description = """
            Truy xuất thông tin về KHU THỂ THAO GoalZone từ tài liệu đã được nạp vector.
            Gọi tool này khi khách hàng hỏi về: địa chỉ, cơ sở, giờ hoạt động, chính sách đặt sân/hủy sân,
            bảng giá, phương thức thanh toán hoặc các thông tin khác có trong tài liệu
            (ví dụ: "Khu thể thao mở cửa từ mấy giờ?", "Địa chỉ ở đâu?").
            Thực hiện similarity search trên bảng vector_store và trả về đoạn nội dung liên quan nhất.
            """)
    public String getSportsComplexInfo(
            @ToolParam(description = "Câu hỏi của khách hàng về khu thể thao GoalZone", required = true) String question) {
        SearchRequest request = SearchRequest.builder()
                .query(question.trim())
                .topK(5)
                .similarityThreshold(0.5)
                .build();
        return vectorStore.similaritySearch(request).stream()
                .map(document -> document.getText())
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    private String formatPitches(List<Pitch> pitches) {
        if (pitches.isEmpty()) {
            return "Không tìm thấy sân nào phù hợp.";
        }
        return pitches.stream()
                .map(p -> String.format(
                        "- Sân: %s | Loại sân: %s | Giá: %,.0f VNĐ | Số giờ còn trống: %d giờ | Mô tả: %s",
                        p.getName(),
                        p.getPitchType() != null ? p.getPitchType().getName() : "N/A",
                        p.getPrice(),
                        p.getStock(),
                        p.getDescription() != null ? p.getDescription() : "N/A"))
                .collect(Collectors.joining("\n"));
    }
}
