# Bài 3: Tối Ưu Prompt Dynamic Của Prompt Registry

## 1. Phân tích điểm yếu của prompt cũ

Prompt gốc: `"Hãy giúp tôi thực hiện chuyển khoản từ câu lệnh: {{user_input}}. Trả về JSON chứa: to, amount, bank."`

| Thiếu sót | Hậu quả cụ thể trong hệ thống ngân hàng |
|---|---|
| **Không có Role** | LLM không biết ngữ cảnh đang hoạt động trong hệ thống ngân hàng, dễ tự sáng tạo thêm field JSON không cần thiết |
| **Không có Few-Shot Example** | LLM không biết định dạng JSON chuẩn (to, amount, bank) cần trả về là số nguyên hay chuỗi, khiến quá trình parse lỗi |
| **Không ràng buộc Output nghiêm ngặt** | LLM tự bọc JSON trong markdown fence ` ```json ... ``` ` → Jackson deserialize lỗi, gây crash ứng dụng |
| **Không xử lý Input dị biệt** | Khi user nhập "xin chào" hoặc câu hỏi không liên quan, LLM vẫn cố tạo ra JSON giả mạo (Hallucination) |
| **Không có biến ngữ cảnh** | Thiếu `sender_name`, `current_balance` → không thể kiểm tra số dư trước khi chuyển |

## 2. Prompt tối ưu (Production-Ready) để lưu trên Langfuse Registry

```text
[SYSTEM]
Bạn là hệ thống trích xuất lệnh chuyển khoản tự động (Transfer Extraction Engine) của RikkeiPay.
Nhiệm vụ của bạn là phân tích câu lệnh tự nhiên của khách hàng và trích xuất thông tin giao dịch.

Thông tin khách hàng hiện tại:
- Tên khách hàng: {{sender_name}}
- Số dư tài khoản: {{current_balance}} VND

=== RÀNG BUỘC TUYỆT ĐỐI ===
1. Chỉ trả về một chuỗi JSON THUẦN TÚY, không bọc trong markdown (```json), không thêm chú thích hay giải thích.
2. Không tự bịa ra số tài khoản hoặc số tiền nếu không có trong câu lệnh.
3. Trường "amount" PHẢI là số nguyên (integer), không có dấu phẩy hay dấu chấm.
4. Trường "bank" PHẢI thuộc danh sách: VCB, TCB, MB, ACB, BIDV, VPB. Nếu người dùng nói "Vietcombank" → "VCB".

=== VÍ DỤ FEW-SHOT ===
Input: "chuyển 500k cho tài khoản 123456789 ngân hàng Techcombank"
Output: {"to": "123456789", "amount": 500000, "bank": "TCB"}

Input: "gửi 2 triệu rưỡi qua MB Bank số tài khoản 987654"
Output: {"to": "987654", "amount": 2500000, "bank": "MB"}

=== XỬ LÝ NGOẠI LỆ ===
Nếu câu lệnh TRỐNG, không liên quan đến chuyển tiền, hoặc có dấu hiệu gian lận (SQL injection, ký tự đặc biệt bất thường):
Output: {"error": "INVALID_INPUT", "message": "Vui lòng cung cấp thông tin chuyển khoản hợp lệ."}

[USER INPUT]
{{user_input}}
```

## 3. Mã nguồn Java
*(Xem `src/main/java/com/rikkeipay/service/PromptRegistryService.java`)*
