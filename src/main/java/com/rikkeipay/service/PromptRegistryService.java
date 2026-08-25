package com.rikkeipay.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Minh họa truy xuất Prompt từ Langfuse Prompt Registry và binding tham số động.
 * (Trong thực tế dùng Langfuse SDK để gọi API lấy prompt; ở đây mô phỏng bằng template local)
 */
@Service
public class PromptRegistryService {

    private static final Logger log = LoggerFactory.getLogger(PromptRegistryService.class);
    private final ChatClient chatClient;

    public PromptRegistryService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String executeTransferWithRegistryPrompt(
            String senderName,
            String currentBalance,
            String userInput) {

        // Mô phỏng prompt được fetch từ Langfuse Prompt Registry (label: "production", name: "transfer-extraction")
        String promptTemplate = fetchPromptFromRegistry("transfer-extraction", "production");

        // Binding tham số động vào prompt template
        String boundPrompt = promptTemplate
                .replace("{{sender_name}}", senderName)
                .replace("{{current_balance}}", currentBalance)
                .replace("{{user_input}}", userInput);

        log.info("Đang gửi Prompt đã bind tham số tới LLM...");

        return chatClient.prompt()
                .user(boundPrompt)
                .call()
                .content();
    }

    /**
     * Giả lập lấy prompt từ Langfuse Registry.
     * Trong thực tế: LangfuseClient.getPrompt(name, label)
     */
    private String fetchPromptFromRegistry(String name, String label) {
        log.info("Fetching prompt '{}' với label '{}' từ Langfuse Registry...", name, label);
        // Trả về nội dung prompt tối ưu (xem README để xem nội dung đầy đủ)
        return """
                [SYSTEM]
                Bạn là hệ thống trích xuất lệnh chuyển khoản của RikkeiPay. Trả về JSON THUẦN TÚY không chứa markdown.
                Khách hàng: {{sender_name}} | Số dư hiện tại: {{current_balance}} VND.
                
                [USER INPUT]
                {{user_input}}
                
                [OUTPUT FORMAT - BẮT BUỘC]
                Trả về đúng định dạng JSON sau, không thêm bất kỳ ký tự nào:
                {"to": "<số tài khoản>", "amount": <số tiền nguyên>, "bank": "<mã ngân hàng>"}
                
                [EXCEPTION HANDLING]
                Nếu input trống hoặc không liên quan đến chuyển tiền, trả về:
                {"error": "INVALID_INPUT", "message": "Vui lòng cung cấp thông tin chuyển khoản hợp lệ."}
                """;
    }
}
