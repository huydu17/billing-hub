/*
 * ==============================================================================
 * BILLINGHUB - B2B ENTERPRISE SUBSCRIPTION BILLING & CRM SYSTEM
 * SEED DATASET (COMPREHENSIVE B2B SEED DATA)
 * Engine: InnoDB - Charset: utf8mb4
 * Generated for local development, demonstration and testing.
 * ==============================================================================
 */

USE billing_hub;
SET NAMES 'utf8mb4';
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 1. CLEAN EXISTING DATA (EXCEPT ADMIN & INITIAL ROLES)
-- ----------------------------------------------------------------------------
DELETE FROM payments;
DELETE FROM invoice_items;
DELETE FROM invoices;
DELETE FROM subscriptions;
DELETE FROM service_price_history;
DELETE FROM services;
DELETE FROM customer_activities;
DELETE FROM customers;
DELETE FROM system_audit_logs;
DELETE FROM user_events;
DELETE FROM user_roles WHERE user_id > 1;
DELETE FROM users WHERE id > 1;

ALTER TABLE users AUTO_INCREMENT = 2;
ALTER TABLE customers AUTO_INCREMENT = 1;
ALTER TABLE customer_activities AUTO_INCREMENT = 1;
ALTER TABLE services AUTO_INCREMENT = 1;
ALTER TABLE service_price_history AUTO_INCREMENT = 1;
ALTER TABLE subscriptions AUTO_INCREMENT = 1;
ALTER TABLE invoices AUTO_INCREMENT = 1;
ALTER TABLE invoice_items AUTO_INCREMENT = 1;
ALTER TABLE payments AUTO_INCREMENT = 1;
ALTER TABLE system_audit_logs AUTO_INCREMENT = 1;
ALTER TABLE user_events AUTO_INCREMENT = 1;

-- ----------------------------------------------------------------------------
-- 2. SEED USERS & USER ROLES
-- ----------------------------------------------------------------------------
-- Super Admin already exists at ID 1 (admin@billinghub.vn)
INSERT INTO users (id, first_name, last_name, email, password, address, phone, title, bio, enabled, non_locked, using_mfa, image_url, created_at)
VALUES
(2, 'Lâm', 'Hoàng Văn', 'hoang.sale@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'Hà Nội', '0912345001', 'Trưởng phòng Kinh doanh', 'Phụ trách khách hàng Doanh nghiệp khu vực phía Bắc', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135715.png', '2026-05-01 08:00:00'),
(3, 'Linh', 'Trần Diệu', 'linh.sale@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'TP. Hồ Chí Minh', '0912345002', 'Chuyên viên Kinh doanh B2B', 'Phụ trách phát triển giải pháp SaaS & Cloud PBX', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135789.png', '2026-05-10 09:30:00'),
(4, 'Tuấn', 'Nguyễn Anh', 'tuan.sale@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'Đà Nẵng', '0912345003', 'Chuyên viên Phát triển Thị trường', 'Phụ trách khách hàng B2B miền Trung và Tây Nguyên', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135768.png', '2026-06-01 10:15:00'),
(5, 'Mai', 'Đặng Phương', 'mai.ketoan@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'Hà Nội', '0912345004', 'Kế toán trưởng', 'Quản lý tài chính, chốt cước hóa đơn và báo cáo công nợ', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135823.png', '2026-05-01 08:30:00'),
(6, 'Hương', 'Vũ Thu', 'huong.ketoan@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'TP. Hồ Chí Minh', '0912345005', 'Kế toán Thanh toán & Đối soát', 'Theo dõi dòng tiền, thu nợ và đối soát sao kê ngân hàng', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135810.png', '2026-06-15 14:00:00'),
(7, 'Dũng', 'Lê Tiến', 'dung.manager@billinghub.vn', '$2a$12$rUe5lcBY7npcbhlqVlcpGOGebSg5Nnj55ayK571VTg9CWvcZgESOG', 'Hà Nội', '0912345006', 'Giám đốc Vận hành B2B', 'Giám sát hoạt động kinh doanh, dịch vụ và SLA khách hàng', 1, 1, 0, 'https://cdn-icons-png.flaticon.com/512/3135/3135755.png', '2026-05-01 07:45:00');

-- Gán vai trò cho Users (tra cứu theo tên vai trò để tránh lệch role_id)
INSERT INTO user_roles (user_id, role_id)
VALUES
(2, (SELECT id FROM roles WHERE name = 'SALE')),
(3, (SELECT id FROM roles WHERE name = 'SALE')),
(4, (SELECT id FROM roles WHERE name = 'SALE')),
(5, (SELECT id FROM roles WHERE name = 'ACCOUNTANT')),
(6, (SELECT id FROM roles WHERE name = 'ACCOUNTANT')),
(7, (SELECT id FROM roles WHERE name = 'MANAGER'));

-- ----------------------------------------------------------------------------
-- 3. SEED SERVICES (B2B SaaS & CLOUD PACKAGES)
-- ----------------------------------------------------------------------------
INSERT INTO services (id, name, description, price, tax_rate, is_active, created_at, updated_at)
VALUES
(1, 'Cloud Server Enterprise Dedicated', 'Hạ tầng máy chủ ảo hiệu năng cao (vCPU 16, RAM 32GB, NVMe 500GB, Băng thông 1Gbps, Cam kết SLA 99.99%)', 4500000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(2, 'Tổng đài thông minh VoIP Cloud PBX', 'Hệ thống tổng đài ảo đa kênh (100 máy nhánh, IVR thông minh, ghi âm cuộc gọi AI, tích hợp CRM)', 1200000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-08-01 10:00:00'),
(3, 'CRM B2B & Email Marketing Automation', 'Quản lý quan hệ khách hàng B2B, quản lý kênh bán hàng (Pipeline), tự động hóa chiến dịch Email CSKH', 890000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(4, 'Hóa đơn điện tử e-Invoice Enterprise', 'Phần mềm phát hành & truyền nhận hóa đơn điện tử chuẩn Tổng cục Thuế (Gói 10,000 số hóa đơn)', 2800000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-09-01 11:30:00'),
(5, 'Chữ ký số từ xa Cloud HSM CA', 'Giải pháp ký số số hóa hợp đồng điện tử từ xa qua thiết bị di động, chứng thư số bảo mật cấp cao (Gói 2 năm)', 1750000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(6, 'Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 'Lưu trữ đối tượng (S3 Compatible), sao lưu tự động hàng ngày, mã hóa AES-256 an toàn dữ liệu doanh nghiệp', 3500000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(7, 'Cổng thanh toán B2B Payment Gateway', 'Tích hợp thu hộ tự động qua QR Code VietQR, Thẻ quốc tế, Đối soát biến động số dư ngân hàng theo thời gian thực', 950000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(8, 'Hỗ trợ kỹ thuật SLA 24/7 Premium IT Support', 'Dịch vụ chuyên gia hỗ trợ kỹ thuật trực tiếp, phản hồi sự cố khẩn cấp dưới 15 phút, bảo trì định kỳ', 6000000.00, 10.00, 1, '2026-05-01 09:00:00', '2026-05-01 09:00:00');

-- Lịch sử biến động giá dịch vụ (ServicePriceHistory)
INSERT INTO service_price_history (service_id, old_price, new_price, old_tax_rate, new_tax_rate, changed_by, changed_at)
VALUES
(2, 990000.00, 1200000.00, 10.00, 10.00, 1, '2026-08-01 10:00:00'),
(4, 2500000.00, 2800000.00, 8.00, 10.00, 1, '2026-09-01 11:30:00'),
(1, 4200000.00, 4500000.00, 10.00, 10.00, 1, '2026-07-15 14:20:00'),
(6, 3000000.00, 3500000.00, 10.00, 10.00, 1, '2026-08-20 16:45:00');

-- ----------------------------------------------------------------------------
-- 4. SEED CUSTOMERS (ENTERPRISE & INDIVIDUAL)
-- ----------------------------------------------------------------------------
INSERT INTO customers (id, name, email, phone, address, type, status, is_deleted, created_by, created_at)
VALUES
(1, 'Công ty CP Công nghệ VinaTech', 'contact@vinatech.vn', '02438889999', 'Tòa nhà Keangnam Landmark 72, Mễ Trì, Nam Từ Liêm, Hà Nội', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-05-02 08:30:00'),
(2, 'Công ty TNHH Logistics An Phát', 'info@anphatlogistics.com', '02839998888', '120 Võ Văn Tần, Phường Võ Thị Sáu, Quận 3, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-05-05 09:15:00'),
(3, 'Công ty CP Dược phẩm Phương Nam', 'phuongnam@pharma.vn', '02923888777', 'Lô 12 KCN Trà Nóc 1, Quận Bình Thủy, Cần Thơ', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-05-10 10:00:00'),
(4, 'Công ty CP Bất động sản Khang Điền Việt', 'sales@khangdienviet.com', '02837776666', 'Tòa nhà Landmark 81, 720A Điện Biên Phủ, Bình Thạnh, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-05-15 11:20:00'),
(5, 'Chuỗi Highlands Food & Beverage Group', 'contact@highlandsfg.vn', '02436665555', '182 Lê Duẩn, Phường Nguyễn Du, Quận Hai Bà Trưng, Hà Nội', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-05-20 13:45:00'),
(6, 'Ngân hàng Số DigiBank Toàn Cầu', 'tech@digibank.vn', '02838881111', 'Tòa nhà Bitexco Financial, 2 Hải Triều, Bến Nghé, Quận 1, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-05-25 14:10:00'),
(7, 'Công ty May mặc Thời trang Biluxury', 'info@biluxury.vn', '02439992222', 'KCN Đình Trám, Thị trấn Nếnh, Việt Yên, Bắc Giang', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-06-01 08:50:00'),
(8, 'Công ty CP Xây dựng Hòa Bình Cons', 'contact@hoabinhcons.vn', '02838223344', '235 Đồng Khởi, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-06-05 09:30:00'),
(9, 'Nông sản Sạch GreenFarm Việt Nam', 'contact@greenfarm.vn', '02633888999', '56 Hùng Vương, Phường 9, TP. Đà Lạt, Lâm Đồng', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-06-10 10:40:00'),
(10, 'Công ty Thiết bị Y tế Tân Bình', 'contact@tanbinhmed.vn', '02838445566', '15 Hoàng Hoa Thám, Phường 13, Tân Bình, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-06-15 11:15:00'),
(11, 'Công ty CP Vận tải Biển Alpha Trans', 'alphatrans@ocean.vn', '02253888999', '10 Lê Hồng Phong, Đông Khê, Ngô Quyền, Hải Phòng', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-06-20 14:00:00'),
(12, 'Nội thất Gỗ Sài Gòn Furniture', 'info@saigonfurniture.com', '02743888222', 'Đại lộ Tự Do, KCN VSIP 1, Thuận An, Bình Dương', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-06-25 15:20:00'),
(13, 'Cơ khí Chính xác Thăng Long CNC', 'contact@thanglongcnc.vn', '02437661122', 'Đường số 2, KCN Thăng Long 1, Đông Anh, Hà Nội', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-07-01 09:00:00'),
(14, 'Công ty CP Bao bì & In ấn Á Châu', 'achau@achaupack.vn', '02837554433', 'Lô B2 KCN Tân Tạo, Phường Tân Tạo, Bình Tân, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-07-05 10:10:00'),
(15, 'Tổ hợp Công nghệ Giáo dục EduNext', 'hello@edunext.edu.vn', '02435558899', 'Tòa nhà Charmvit, 117 Trần Duy Hưng, Cầu Giấy, Hà Nội', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-07-10 11:30:00'),
(16, 'Tập đoàn Thủy hải sản Minh Phú Seafood', 'minhphu@seafood.vn', '02903888444', 'KCN Phường 8, Đường Lý Thường Kiệt, TP. Cà Mau', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-07-15 13:40:00'),
(17, 'Dịch vụ Lữ hành & Du lịch Sài Gòn Tourist', 'saigon@travelvn.com', '02838279279', '45 Lê Thánh Tôn, Bến Nghé, Quận 1, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-07-20 14:50:00'),
(18, 'Công ty Truyền thông & Sự kiện Apex Media', 'contact@apexmedia.vn', '02439332211', '72 Bà Triệu, Phường Hàng Bài, Hoàn Kiếm, Hà Nội', 'ENTERPRISE', 'ACTIVE', 0, 2, '2026-07-25 16:00:00'),
(19, 'Công ty TNHH Nhựa Tiền Phong Miền Nam', 'sales@nhuatienphong.vn', '02743777888', 'Đường ĐT 743, KCN Sóng Thần 2, Dĩ An, Bình Dương', 'ENTERPRISE', 'ACTIVE', 0, 3, '2026-08-01 08:30:00'),
(20, 'Công ty CP Năng lượng Mặt trời SolarV', 'info@solarv.vn', '02837890123', '22 Nguyễn Văn Linh, Phường Tân Phong, Quận 7, TP. Hồ Chí Minh', 'ENTERPRISE', 'ACTIVE', 0, 4, '2026-08-05 09:20:00'),
(21, 'Công ty CP Công nghệ Trợ lý ảo VBot AI', 'contact@vbot.ai', '02432223344', 'Tòa nhà FPT Cầu Giấy, Phố Duy Tân, Dịch Vọng Hậu, Cầu Giấy, Hà Nội', 'ENTERPRISE', 'LEAD', 0, 2, '2026-08-10 10:15:00'),
(22, 'Công ty Xuất Nhập khẩu Hưng Thịnh Phát', 'hungthinh@exportvn.com', '02838992211', '88 Bạch Đằng, Phường 2, Tân Bình, TP. Hồ Chí Minh', 'ENTERPRISE', 'LEAD', 0, 3, '2026-08-15 11:00:00'),
(23, 'Hệ thống Chuỗi Phòng khám Đa khoa Medic', 'clinic@medicvn.com', '02438883322', '108 Giải Phóng, Phường Phương Mai, Đống Đa, Hà Nội', 'ENTERPRISE', 'LEAD', 0, 4, '2026-08-20 13:30:00'),
(24, 'Dịch vụ Vệ sinh Công nghiệp Hoàn Mỹ Clean', 'info@hoanmy.vn', '02838441122', '234 Cộng Hòa, Phường 12, Tân Bình, TP. Hồ Chí Minh', 'ENTERPRISE', 'SUSPENDED', 0, 2, '2026-08-25 14:45:00'),
(25, 'Công ty Thương mại Quốc tế Đại Nam', 'dainam@trade.com.vn', '02437774455', '52 Nguyễn Chí Thanh, Láng Thượng, Đống Đa, Hà Nội', 'ENTERPRISE', 'CHURNED', 0, 3, '2026-09-01 15:30:00'),
(26, 'Nguyễn Thành Long (Chủ chuỗi bán lẻ)', 'long.nguyen@gmail.com', '0912345678', 'Khu biệt thự Thảo Điền, TP. Thủ Đức, TP. Hồ Chí Minh', 'INDIVIDUAL', 'ACTIVE', 0, 4, '2026-09-05 09:00:00'),
(27, 'Trần Thị Mai Phương (Kinh doanh online)', 'phuong.tran@outlook.com', '0987654321', 'Chung cư The Zei, Lê Đức Thọ, Mỹ Đình, Nam Từ Liêm, Hà Nội', 'INDIVIDUAL', 'ACTIVE', 0, 2, '2026-09-10 10:30:00'),
(28, 'Lê Quốc Hưng (Tư vấn tài chính độc lập)', 'hung.le@gmail.com', '0903456789', '28 Bạch Đằng, Phường Thạch Thang, Hải Châu, Đà Nẵng', 'INDIVIDUAL', 'LEAD', 0, 3, '2026-09-15 11:20:00'),
(29, 'Phạm Thu Trang (Giám đốc dự án tự do)', 'trang.pham@yahoo.com', '0938112233', '15 Trần Quang Khải, Phường Tân Định, Quận 1, TP. Hồ Chí Minh', 'INDIVIDUAL', 'LEAD', 0, 4, '2026-09-20 14:15:00'),
(30, 'Đỗ Minh Trí (Đại lý phân phối phần mềm)', 'tri.do@gmail.com', '0979887766', '45 Mậu Thân, Phường An Khánh, Ninh Kiều, Cần Thơ', 'INDIVIDUAL', 'SUSPENDED', 0, 2, '2026-09-25 16:00:00');

-- ----------------------------------------------------------------------------
-- 5. SEED CUSTOMER ACTIVITIES (CRM INTERACTION LOGS)
-- ----------------------------------------------------------------------------
INSERT INTO customer_activities (customer_id, user_id, action, notes, created_at)
VALUES
(1, 2, 'GẶP MẶT TRỰC TIẾP', 'Đã gặp Giám đốc CNTT VinaTech tại Keangnam, thống nhất nâng cấp hạ tầng Cloud Server 32GB RAM.', '2026-05-03 14:00:00'),
(1, 2, 'KÝ KẾT HỢP ĐỒNG', 'Ký hợp đồng dịch vụ Cloud Server 12 tháng, hình thức thanh toán theo tháng.', '2026-05-04 10:30:00'),
(2, 3, 'CUỘC GỌI TƯ VẤN', 'Gọi điện tư vấn triển khai Tổng đài thông minh VoIP cho 50 chi nhánh logistics.', '2026-05-06 09:15:00'),
(2, 3, 'GỬI BÁO GIÁ', 'Đã gửi báo giá gói Tổng đài VoIP Cloud PBX và nhận được phản hồi tích cực.', '2026-05-07 15:00:00'),
(3, 2, 'GẶP MẶT ĐÀM PHÁN', 'Thuyết trình giải pháp e-Invoice và Cloud Backup đạt chuẩn GxP cho ngành Dược phẩm.', '2026-05-12 11:00:00'),
(4, 4, 'CUỘC GỌI HỖ TRỢ', 'Hỗ trợ kỹ thuật tích hợp CRM B2B vào hệ thống quản lý sàn giao dịch bất động sản.', '2026-05-18 16:30:00'),
(5, 3, 'GỬI BÁO GIÁ', 'Báo giá giải pháp Tổng đài đặt bàn và kết nối thanh toán tự động cho chuỗi 150 cửa hàng F&B.', '2026-05-22 14:20:00'),
(6, 2, 'KÝ KẾT HỢP ĐỒNG', 'Hoàn tất ký hợp đồng dịch vụ Hỗ trợ kỹ thuật cao cấp SLA 24/7 và Cloud HSM.', '2026-05-28 09:45:00'),
(7, 4, 'EMAIL CSKH', 'Gửi email hướng dẫn kích hoạt 10,000 số hóa đơn điện tử e-Invoice và tích hợp kế toán MISA.', '2026-06-03 10:00:00'),
(8, 3, 'CUỘC GỌI TƯ VẤN', 'Khảo sát nhu cầu lưu trữ bản vẽ công trình xây dựng dung lượng lớn lên Cloud Backup 10TB.', '2026-06-08 14:15:00'),
(9, 2, 'GẶP MẶT TRỰC TIẾP', 'Trao đổi hợp đồng dịch vụ phần mềm quản lý đơn hàng và chữ ký số từ xa tại Đà Lạt.', '2026-06-12 11:30:00'),
(10, 4, 'XỬ LÝ SỰ CỐ', 'Hỗ trợ kỹ thuật cấu hình Firewall và cấp phát IP tĩnh cho máy chủ thiết bị y tế.', '2026-06-18 16:00:00'),
(11, 3, 'GỬI BÁO GIÁ', 'Gửi báo giá dịch vụ Cổng thanh toán quốc tế và lưu trữ sao lưu hải trình tàu biển.', '2026-06-22 10:45:00'),
(12, 2, 'CUỘC GỌI TƯ VẤN', 'Tư vấn mở rộng hệ thống CRM cho đội ngũ kinh doanh nội thất Bình Dương.', '2026-06-28 15:30:00'),
(13, 4, 'EMAIL CSKH', 'Xác nhận gia hạn gói dịch vụ Cloud Server thêm 1 năm với chính sách chiết khấu 10%.', '2026-07-03 09:15:00'),
(14, 3, 'KÝ KẾT HỢP ĐỒNG', 'Ký hợp đồng sử dụng hóa đơn điện tử e-Invoice tích hợp phần mềm ERP SAP.', '2026-07-08 14:00:00'),
(15, 2, 'GẶP MẶT TRỰC TIẾP', 'Họp bàn giải pháp chống tấn công DDoS và tối ưu băng thông máy chủ phục vụ 50,000 học viên online.', '2026-07-12 10:30:00'),
(16, 3, 'CUỘC GỌI HỖ TRỢ', 'Hướng dẫn kế toán xuất báo cáo truy xuất nguồn gốc hải sản qua chữ ký số Cloud HSM.', '2026-07-18 11:15:00'),
(17, 4, 'EMAIL CSKH', 'Gửi báo cáo số lượng cuộc gọi tổng đài VoIP trong kỳ cao điểm du lịch hè.', '2026-07-22 16:45:00'),
(18, 2, 'KÝ KẾT HỢP ĐỒNG', 'Ký hợp đồng thuê bao gói CRM B2B và Cổng thanh toán thu hộ vé sự kiện.', '2026-07-28 14:30:00'),
(19, 3, 'CUỘC GỌI TƯ VẤN', 'Tư vấn tích hợp hóa đơn điện tử cho 4 nhà máy sản xuất ống nhựa miền Nam.', '2026-08-03 09:30:00'),
(20, 4, 'GẶP MẶT TRỰC TIẾP', 'Đàm phán dịch vụ lưu trữ dữ liệu cảm biến điện mặt trời áp mái 10TB.', '2026-08-08 15:00:00'),
(21, 2, 'CUỘC GỌI TƯ VẤN', 'Liên hệ tiếp cận khách hàng tiềm năng VBot AI, hẹn lịch demo giải pháp Cloud Server.', '2026-08-12 10:00:00'),
(22, 3, 'GỬI BÁO GIÁ', 'Gửi báo giá dịch vụ chữ ký số doanh nghiệp phục vụ thủ tục hải quan xuất nhập khẩu.', '2026-08-18 14:15:00'),
(23, 4, 'EMAIL CSKH', 'Giới thiệu giải pháp tổng đài đặt lịch khám bệnh thông minh cho chuỗi phòng khám.', '2026-08-22 11:30:00'),
(24, 2, 'NHẮC NỢ CÔNG NỢ', 'Gọi điện nhắc nhở công ty Hoàn Mỹ về hóa đơn cước đã quá hạn thanh toán 30 ngày.', '2026-08-28 16:00:00'),
(25, 3, 'XÁC NHẬN HỦY DỊCH VỤ', 'Tiếp nhận yêu cầu chấm dứt hợp đồng do công ty Đại Nam tái cơ cấu thu hẹp kinh doanh.', '2026-09-02 10:15:00'),
(26, 4, 'EMAIL CSKH', 'Gửi thông báo gia hạn dịch vụ Cloud Backup cá nhân định kỳ hàng tháng.', '2026-09-08 14:00:00'),
(27, 2, 'CUỘC GỌI TƯ VẤN', 'Tư vấn nâng cấp phần mềm CRM B2B hỗ trợ tự động gửi tin nhắn Zalo ZNS cho khách mua lẻ.', '2026-09-12 09:45:00'),
(28, 3, 'GỬI BÁO GIÁ', 'Gửi báo giá dịch vụ chữ ký số cá nhân cho chuyên gia tư vấn Lê Quốc Hưng.', '2026-09-18 15:20:00'),
(29, 4, 'CUỘC GỌI TƯ VẤN', 'Tư vấn gói Cloud Server cá nhân phục vụ chạy thử nghiệm ứng dụng di động.', '2026-09-22 11:00:00'),
(30, 2, 'NHẮC NỢ CÔNG NỢ', 'Gửi email và thông báo tạm khóa tài khoản do quá hạn thanh toán cước 2 tháng liên tiếp.', '2026-09-28 16:30:00');

-- ----------------------------------------------------------------------------
-- 6. SEED SUBSCRIPTIONS (CONTRACTS)
-- ----------------------------------------------------------------------------
INSERT INTO subscriptions (id, customer_id, service_id, status, billing_cycle, contracted_price, start_date, end_date, next_bill_date, created_by, created_at, updated_at)
VALUES
(1, 1, 1, 'ACTIVE', 'MONTHLY', 4500000.00, '2026-05-01', NULL, '2026-11-01', 2, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(2, 1, 6, 'ACTIVE', 'MONTHLY', 3500000.00, '2026-06-01', NULL, '2026-11-01', 2, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(3, 2, 2, 'ACTIVE', 'MONTHLY', 1200000.00, '2026-05-15', NULL, '2026-11-15', 3, '2026-05-15 09:00:00', '2026-05-15 09:00:00'),
(4, 3, 4, 'ACTIVE', 'YEARLY', 2800000.00, '2026-05-10', '2027-05-10', '2027-05-10', 2, '2026-05-10 09:00:00', '2026-05-10 09:00:00'),
(5, 3, 6, 'ACTIVE', 'MONTHLY', 3500000.00, '2026-06-01', NULL, '2026-11-01', 2, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(6, 4, 3, 'ACTIVE', 'MONTHLY', 890000.00, '2026-05-20', NULL, '2026-11-20', 4, '2026-05-20 09:00:00', '2026-05-20 09:00:00'),
(7, 4, 7, 'ACTIVE', 'MONTHLY', 950000.00, '2026-06-01', NULL, '2026-11-01', 4, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(8, 5, 2, 'ACTIVE', 'MONTHLY', 1200000.00, '2026-05-25', NULL, '2026-11-25', 3, '2026-05-25 09:00:00', '2026-05-25 09:00:00'),
(9, 6, 8, 'ACTIVE', 'MONTHLY', 6000000.00, '2026-06-01', NULL, '2026-11-01', 2, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(10, 6, 5, 'ACTIVE', 'YEARLY', 1750000.00, '2026-06-01', '2027-06-01', '2027-06-01', 2, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(11, 7, 4, 'ACTIVE', 'YEARLY', 2800000.00, '2026-06-05', '2027-06-05', '2027-06-05', 4, '2026-06-05 09:00:00', '2026-06-05 09:00:00'),
(12, 8, 6, 'ACTIVE', 'MONTHLY', 3500000.00, '2026-06-10', NULL, '2026-11-10', 3, '2026-06-10 09:00:00', '2026-06-10 09:00:00'),
(13, 9, 5, 'ACTIVE', 'YEARLY', 1750000.00, '2026-06-15', '2027-06-15', '2027-06-15', 2, '2026-06-15 09:00:00', '2026-06-15 09:00:00'),
(14, 9, 3, 'ACTIVE', 'MONTHLY', 890000.00, '2026-06-15', NULL, '2026-11-15', 2, '2026-06-15 09:00:00', '2026-06-15 09:00:00'),
(15, 10, 1, 'ACTIVE', 'MONTHLY', 4500000.00, '2026-06-20', NULL, '2026-11-20', 4, '2026-06-20 09:00:00', '2026-06-20 09:00:00'),
(16, 11, 7, 'ACTIVE', 'MONTHLY', 950000.00, '2026-06-25', NULL, '2026-11-25', 3, '2026-06-25 09:00:00', '2026-06-25 09:00:00'),
(17, 12, 3, 'ACTIVE', 'MONTHLY', 890000.00, '2026-07-01', NULL, '2026-11-01', 2, '2026-07-01 09:00:00', '2026-07-01 09:00:00'),
(18, 13, 1, 'ACTIVE', 'MONTHLY', 4500000.00, '2026-07-05', NULL, '2026-11-05', 4, '2026-07-05 09:00:00', '2026-07-05 09:00:00'),
(19, 14, 4, 'ACTIVE', 'YEARLY', 2800000.00, '2026-07-10', '2027-07-10', '2027-07-10', 3, '2026-07-10 09:00:00', '2026-07-10 09:00:00'),
(20, 15, 1, 'ACTIVE', 'MONTHLY', 4500000.00, '2026-07-15', NULL, '2026-11-15', 2, '2026-07-15 09:00:00', '2026-07-15 09:00:00'),
(21, 15, 6, 'ACTIVE', 'MONTHLY', 3500000.00, '2026-07-15', NULL, '2026-11-15', 2, '2026-07-15 09:00:00', '2026-07-15 09:00:00'),
(22, 16, 5, 'ACTIVE', 'YEARLY', 1750000.00, '2026-07-20', '2027-07-20', '2027-07-20', 3, '2026-07-20 09:00:00', '2026-07-20 09:00:00'),
(23, 17, 2, 'ACTIVE', 'MONTHLY', 1200000.00, '2026-07-25', NULL, '2026-11-25', 4, '2026-07-25 09:00:00', '2026-07-25 09:00:00'),
(24, 18, 3, 'ACTIVE', 'MONTHLY', 890000.00, '2026-08-01', NULL, '2026-11-01', 2, '2026-08-01 09:00:00', '2026-08-01 09:00:00'),
(25, 18, 7, 'ACTIVE', 'MONTHLY', 950000.00, '2026-08-01', NULL, '2026-11-01', 2, '2026-08-01 09:00:00', '2026-08-01 09:00:00'),
(26, 19, 4, 'ACTIVE', 'YEARLY', 2800000.00, '2026-08-05', '2027-08-05', '2027-08-05', 3, '2026-08-05 09:00:00', '2026-08-05 09:00:00'),
(27, 20, 6, 'EXPIRING', 'MONTHLY', 3500000.00, '2026-08-10', NULL, '2026-11-10', 4, '2026-08-10 09:00:00', '2026-08-10 09:00:00'),
(28, 24, 2, 'EXPIRING', 'MONTHLY', 1200000.00, '2026-06-01', NULL, '2026-09-01', 2, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(29, 25, 1, 'CANCELLED', 'MONTHLY', 4500000.00, '2026-05-01', NULL, '2026-08-01', 3, '2026-05-01 09:00:00', '2026-05-01 09:00:00'),
(30, 26, 6, 'ACTIVE', 'MONTHLY', 3500000.00, '2026-09-01', NULL, '2026-11-01', 4, '2026-09-01 09:00:00', '2026-09-01 09:00:00');

-- ----------------------------------------------------------------------------
-- 7. SEED INVOICES & INVOICE ITEMS
-- ----------------------------------------------------------------------------
INSERT INTO invoices (id, invoice_number, customer_id, subscription_id, subtotal, discount, tax_rate, tax_amount, total_amount, status, billing_period, issue_date, due_date, notes, created_by, created_at)
VALUES
(1, 'INV-2026-0001', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-05', '2026-05-01', '2026-05-15', 'Cước dịch vụ kỳ 2026-05', 5, '2026-05-01 08:00:00'),
(2, 'INV-2026-0002', 2, 3, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'PAID', '2026-05', '2026-05-15', '2026-05-30', 'Cước dịch vụ kỳ 2026-05', 5, '2026-05-15 08:00:00'),
(3, 'INV-2026-0003', 3, 4, 2800000.00, 100000.00, 10.00, 270000.00, 2970000.00, 'PAID', '2026-05', '2026-05-10', '2026-05-25', 'Cước dịch vụ kỳ 2026-05', 5, '2026-05-10 08:00:00'),
(4, 'INV-2026-0004', 4, 6, 890000.00, 0.00, 10.00, 89000.00, 979000.00, 'PAID', '2026-05', '2026-05-20', '2026-06-05', 'Cước dịch vụ kỳ 2026-05', 5, '2026-05-20 08:00:00'),
(5, 'INV-2026-0005', 5, 8, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'PAID', '2026-05', '2026-05-25', '2026-06-10', 'Cước dịch vụ kỳ 2026-05', 6, '2026-05-25 08:00:00'),
(6, 'INV-2026-0006', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-06', '2026-06-01', '2026-06-15', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-01 08:00:00'),
(7, 'INV-2026-0007', 1, 2, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'PAID', '2026-06', '2026-06-01', '2026-06-15', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-01 08:00:00'),
(8, 'INV-2026-0008', 2, 3, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'PAID', '2026-06', '2026-06-15', '2026-06-30', 'Cước dịch vụ kỳ 2026-06', 6, '2026-06-15 08:00:00'),
(9, 'INV-2026-0009', 3, 5, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'PAID', '2026-06', '2026-06-01', '2026-06-15', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-01 08:00:00'),
(10, 'INV-2026-0010', 6, 9, 6000000.00, 500000.00, 10.00, 550000.00, 6050000.00, 'PAID', '2026-06', '2026-06-01', '2026-06-15', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-01 08:00:00'),
(11, 'INV-2026-0011', 6, 10, 1750000.00, 0.00, 10.00, 175000.00, 1925000.00, 'PAID', '2026-06', '2026-06-01', '2026-06-15', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-01 08:00:00'),
(12, 'INV-2026-0012', 7, 11, 2800000.00, 0.00, 10.00, 280000.00, 3080000.00, 'PAID', '2026-06', '2026-06-05', '2026-06-20', 'Cước dịch vụ kỳ 2026-06', 6, '2026-06-05 08:00:00'),
(13, 'INV-2026-0013', 8, 12, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'PAID', '2026-06', '2026-06-10', '2026-06-25', 'Cước dịch vụ kỳ 2026-06', 6, '2026-06-10 08:00:00'),
(14, 'INV-2026-0014', 9, 13, 1750000.00, 0.00, 10.00, 175000.00, 1925000.00, 'PAID', '2026-06', '2026-06-15', '2026-06-30', 'Cước dịch vụ kỳ 2026-06', 5, '2026-06-15 08:00:00'),
(15, 'INV-2026-0015', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-07', '2026-07-01', '2026-07-15', 'Cước dịch vụ kỳ 2026-07', 5, '2026-07-01 08:00:00'),
(16, 'INV-2026-0016', 10, 15, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-07', '2026-07-01', '2026-07-15', 'Cước dịch vụ kỳ 2026-07', 6, '2026-07-01 08:00:00'),
(17, 'INV-2026-0017', 12, 17, 890000.00, 0.00, 10.00, 89000.00, 979000.00, 'PAID', '2026-07', '2026-07-01', '2026-07-15', 'Cước dịch vụ kỳ 2026-07', 5, '2026-07-01 08:00:00'),
(18, 'INV-2026-0018', 13, 18, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-07', '2026-07-05', '2026-07-20', 'Cước dịch vụ kỳ 2026-07', 6, '2026-07-05 08:00:00'),
(19, 'INV-2026-0019', 14, 19, 2800000.00, 0.00, 10.00, 280000.00, 3080000.00, 'PAID', '2026-07', '2026-07-10', '2026-07-25', 'Cước dịch vụ kỳ 2026-07', 5, '2026-07-10 08:00:00'),
(20, 'INV-2026-0020', 15, 20, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-07', '2026-07-15', '2026-07-30', 'Cước dịch vụ kỳ 2026-07', 6, '2026-07-15 08:00:00'),
(21, 'INV-2026-0021', 16, 22, 1750000.00, 0.00, 10.00, 175000.00, 1925000.00, 'PAID', '2026-07', '2026-07-20', '2026-08-05', 'Cước dịch vụ kỳ 2026-07', 5, '2026-07-20 08:00:00'),
(22, 'INV-2026-0022', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-08', '2026-08-01', '2026-08-15', 'Cước dịch vụ kỳ 2026-08', 5, '2026-08-01 08:00:00'),
(23, 'INV-2026-0023', 6, 9, 6000000.00, 0.00, 10.00, 600000.00, 6600000.00, 'PAID', '2026-08', '2026-08-01', '2026-08-15', 'Cước dịch vụ kỳ 2026-08', 5, '2026-08-01 08:00:00'),
(24, 'INV-2026-0024', 17, 23, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'PAID', '2026-08', '2026-08-01', '2026-08-15', 'Cước dịch vụ kỳ 2026-08', 6, '2026-08-01 08:00:00'),
(25, 'INV-2026-0025', 18, 24, 890000.00, 0.00, 10.00, 89000.00, 979000.00, 'PAID', '2026-08', '2026-08-01', '2026-08-15', 'Cước dịch vụ kỳ 2026-08', 6, '2026-08-01 08:00:00'),
(26, 'INV-2026-0026', 19, 26, 2800000.00, 0.00, 10.00, 280000.00, 3080000.00, 'PAID', '2026-08', '2026-08-05', '2026-08-20', 'Cước dịch vụ kỳ 2026-08', 5, '2026-08-05 08:00:00'),
(27, 'INV-2026-0027', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'PAID', '2026-09', '2026-09-01', '2026-09-15', 'Cước dịch vụ kỳ 2026-09', 5, '2026-09-01 08:00:00'),
(28, 'INV-2026-0028', 26, 30, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'PAID', '2026-09', '2026-09-01', '2026-09-15', 'Cước dịch vụ kỳ 2026-09', 6, '2026-09-01 08:00:00'),
(29, 'INV-2026-0029', 24, 28, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'OVERDUE', '2026-07', '2026-07-01', '2026-07-15', 'Quá hạn > 90 ngày. Đã gửi thông báo nhắc cước lần 3', 5, '2026-07-01 08:00:00'),
(30, 'INV-2026-0030', 24, 28, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'OVERDUE', '2026-08', '2026-08-01', '2026-08-15', 'Quá hạn > 60 ngày. Chưa thanh toán cước tháng 8', 5, '2026-08-01 08:00:00'),
(31, 'INV-2026-0031', 30, NULL, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'OVERDUE', '2026-08', '2026-08-10', '2026-08-25', 'Khách hàng cá nhân nợ cước Cloud Backup, đã tạm khóa tài khoản', 6, '2026-08-10 08:00:00'),
(32, 'INV-2026-0032', 20, 27, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'OVERDUE', '2026-09', '2026-09-01', '2026-09-15', 'Quá hạn > 30 ngày. Đang đối soát chứng từ thanh toán', 5, '2026-09-01 08:00:00'),
(33, 'INV-2026-0033', 11, 16, 950000.00, 0.00, 10.00, 95000.00, 1045000.00, 'OVERDUE', '2026-09', '2026-09-15', '2026-09-30', 'Kế toán Alpha Trans xin gia hạn thanh toán đến đầu tháng 11', 6, '2026-09-15 08:00:00'),
(34, 'INV-2026-0034', 10, 15, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'OVERDUE', '2026-09', '2026-09-20', '2026-10-05', 'Hóa đơn cước máy chủ chuyên dụng tháng 9, chờ giám đốc duyệt chi', 5, '2026-09-20 08:00:00'),
(35, 'INV-2026-0035', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'ISSUED', '2026-10', '2026-10-01', '2026-11-10', 'Cước dịch vụ kỳ 2026-10', 5, '2026-10-01 08:00:00'),
(36, 'INV-2026-0036', 2, 3, 1200000.00, 0.00, 10.00, 120000.00, 1320000.00, 'ISSUED', '2026-10', '2026-10-15', '2026-11-15', 'Cước dịch vụ kỳ 2026-10', 6, '2026-10-15 08:00:00'),
(37, 'INV-2026-0037', 4, 6, 890000.00, 0.00, 10.00, 89000.00, 979000.00, 'ISSUED', '2026-10', '2026-10-20', '2026-11-20', 'Cước dịch vụ kỳ 2026-10', 5, '2026-10-20 08:00:00'),
(38, 'INV-2026-0038', 6, 9, 6000000.00, 0.00, 10.00, 600000.00, 6600000.00, 'ISSUED', '2026-10', '2026-10-01', '2026-11-10', 'Cước dịch vụ kỳ 2026-10', 5, '2026-10-01 08:00:00'),
(39, 'INV-2026-0039', 8, 12, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'ISSUED', '2026-10', '2026-10-10', '2026-11-15', 'Cước dịch vụ kỳ 2026-10', 6, '2026-10-10 08:00:00'),
(40, 'INV-2026-0040', 15, 20, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'ISSUED', '2026-10', '2026-10-15', '2026-11-15', 'Cước dịch vụ kỳ 2026-10', 5, '2026-10-15 08:00:00'),
(41, 'INV-2026-0041', 1, 1, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'DRAFT', '2026-11', '2026-11-01', '2026-11-15', 'Hóa đơn nháp kỳ cước tháng 11 VinaTech', 5, '2026-11-01 08:00:00'),
(42, 'INV-2026-0042', 3, 5, 3500000.00, 0.00, 10.00, 350000.00, 3850000.00, 'DRAFT', '2026-11', '2026-11-01', '2026-11-15', 'Hóa đơn nháp sao lưu dữ liệu Dược Phương Nam', 6, '2026-11-01 08:00:00'),
(43, 'INV-2026-0043', 18, 24, 890000.00, 0.00, 10.00, 89000.00, 979000.00, 'DRAFT', '2026-11', '2026-11-01', '2026-11-15', 'Hóa đơn nháp CRM B2B Apex Media', 5, '2026-11-01 08:00:00'),
(44, 'INV-2026-0044', 25, 29, 4500000.00, 0.00, 10.00, 450000.00, 4950000.00, 'CANCELLED', '2026-08', '2026-08-01', '2026-08-15', 'Hủy do khách hàng Đại Nam thanh lý hợp đồng trước hạn', 5, '2026-08-01 08:00:00'),
(45, 'INV-2026-0045', 4, 7, 950000.00, 0.00, 10.00, 95000.00, 1045000.00, 'CANCELLED', '2026-07', '2026-07-01', '2026-07-15', 'Hủy do lập trùng kỳ cước cổng thanh toán', 6, '2026-07-01 08:00:00');

INSERT INTO invoice_items (id, invoice_id, service_id, description, quantity, unit_price, amount)
VALUES
(1, 1, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(2, 2, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(3, 3, 4, 'Hóa đơn điện tử e-Invoice Enterprise (10,000 số)', 1, 2800000.00, 2800000.00),
(4, 4, 3, 'Phần mềm CRM B2B & Email Marketing Automation', 1, 890000.00, 890000.00),
(5, 5, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(6, 6, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(7, 7, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(8, 8, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(9, 9, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(10, 10, 8, 'Gói Hỗ trợ kỹ thuật SLA 24/7 Premium IT Support', 1, 6000000.00, 6000000.00),
(11, 11, 5, 'Chữ ký số từ xa Cloud HSM CA (Gói 2 năm)', 1, 1750000.00, 1750000.00),
(12, 12, 4, 'Hóa đơn điện tử e-Invoice Enterprise (10,000 số)', 1, 2800000.00, 2800000.00),
(13, 13, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(14, 14, 5, 'Chữ ký số từ xa Cloud HSM CA (Gói 2 năm)', 1, 1750000.00, 1750000.00),
(15, 15, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(16, 16, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(17, 17, 3, 'Phần mềm CRM B2B & Email Marketing Automation', 1, 890000.00, 890000.00),
(18, 18, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(19, 19, 4, 'Hóa đơn điện tử e-Invoice Enterprise (10,000 số)', 1, 2800000.00, 2800000.00),
(20, 20, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(21, 21, 5, 'Chữ ký số từ xa Cloud HSM CA (Gói 2 năm)', 1, 1750000.00, 1750000.00),
(22, 22, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(23, 23, 8, 'Gói Hỗ trợ kỹ thuật SLA 24/7 Premium IT Support', 1, 6000000.00, 6000000.00),
(24, 24, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(25, 25, 3, 'Phần mềm CRM B2B & Email Marketing Automation', 1, 890000.00, 890000.00),
(26, 26, 4, 'Hóa đơn điện tử e-Invoice Enterprise (10,000 số)', 1, 2800000.00, 2800000.00),
(27, 27, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(28, 28, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(29, 29, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(30, 30, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(31, 31, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(32, 32, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(33, 33, 7, 'Cổng thanh toán B2B Payment Gateway', 1, 950000.00, 950000.00),
(34, 34, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(35, 35, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(36, 36, 2, 'Dịch vụ Tổng đài thông minh VoIP Cloud PBX', 1, 1200000.00, 1200000.00),
(37, 37, 3, 'Phần mềm CRM B2B & Email Marketing Automation', 1, 890000.00, 890000.00),
(38, 38, 8, 'Gói Hỗ trợ kỹ thuật SLA 24/7 Premium IT Support', 1, 6000000.00, 6000000.00),
(39, 39, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(40, 40, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(41, 41, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(42, 42, 6, 'Dịch vụ Lưu trữ & Sao lưu đám mây Cloud Backup 10TB', 1, 3500000.00, 3500000.00),
(43, 43, 3, 'Phần mềm CRM B2B & Email Marketing Automation', 1, 890000.00, 890000.00),
(44, 44, 1, 'Dịch vụ Cloud Server Enterprise Dedicated', 1, 4500000.00, 4500000.00),
(45, 45, 7, 'Cổng thanh toán B2B Payment Gateway', 1, 950000.00, 950000.00);

-- ----------------------------------------------------------------------------
-- 8. SEED PAYMENTS (RECONCILED PAYMENTS)
-- ----------------------------------------------------------------------------
INSERT INTO payments (id, invoice_id, amount, method, status, reference_code, notes, paid_at, recorded_by)
VALUES
(1, 1, 4950000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260501-10000', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-05-01 14:30:00', 5),
(2, 2, 1320000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260515-10001', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-05-15 14:30:00', 6),
(3, 3, 2970000.00, 'CARD', 'CONFIRMED', 'MB-260510-10002', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-05-10 14:30:00', 5),
(4, 4, 979000.00, 'BANK_TRANSFER', 'CONFIRMED', 'BIDV-260520-10003', 'Khách hàng thanh toán chuyển khoản qua cổng BIDV', '2026-05-20 14:30:00', 6),
(5, 5, 1320000.00, 'CASH', 'CONFIRMED', 'CTG-260525-10004', 'Khách hàng thanh toán chuyển khoản qua cổng CTG', '2026-05-25 14:30:00', 5),
(6, 6, 4950000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260601-10005', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-06-01 14:30:00', 6),
(7, 7, 3850000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260601-10006', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-06-01 14:30:00', 5),
(8, 8, 1320000.00, 'CARD', 'CONFIRMED', 'MB-260615-10007', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-06-15 14:30:00', 6),
(9, 9, 3850000.00, 'BANK_TRANSFER', 'CONFIRMED', 'BIDV-260601-10008', 'Khách hàng thanh toán chuyển khoản qua cổng BIDV', '2026-06-01 14:30:00', 5),
(10, 10, 6050000.00, 'CASH', 'CONFIRMED', 'CTG-260601-10009', 'Khách hàng thanh toán chuyển khoản qua cổng CTG', '2026-06-01 14:30:00', 6),
(11, 11, 1925000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260601-10010', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-06-01 14:30:00', 5),
(12, 12, 3080000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260605-10011', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-06-05 14:30:00', 6),
(13, 13, 3850000.00, 'CARD', 'CONFIRMED', 'MB-260610-10012', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-06-10 14:30:00', 5),
(14, 14, 1925000.00, 'BANK_TRANSFER', 'CONFIRMED', 'BIDV-260615-10013', 'Khách hàng thanh toán chuyển khoản qua cổng BIDV', '2026-06-15 14:30:00', 6),
(15, 15, 4950000.00, 'CASH', 'CONFIRMED', 'CTG-260701-10014', 'Khách hàng thanh toán chuyển khoản qua cổng CTG', '2026-07-01 14:30:00', 5),
(16, 16, 4950000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260701-10015', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-07-01 14:30:00', 6),
(17, 17, 979000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260701-10016', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-07-01 14:30:00', 5),
(18, 18, 4950000.00, 'CARD', 'CONFIRMED', 'MB-260705-10017', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-07-05 14:30:00', 6),
(19, 19, 3080000.00, 'BANK_TRANSFER', 'CONFIRMED', 'BIDV-260710-10018', 'Khách hàng thanh toán chuyển khoản qua cổng BIDV', '2026-07-10 14:30:00', 5),
(20, 20, 4950000.00, 'CASH', 'CONFIRMED', 'CTG-260715-10019', 'Khách hàng thanh toán chuyển khoản qua cổng CTG', '2026-07-15 14:30:00', 6),
(21, 21, 1925000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260720-10020', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-07-20 14:30:00', 5),
(22, 22, 4950000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260801-10021', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-08-01 14:30:00', 6),
(23, 23, 6600000.00, 'CARD', 'CONFIRMED', 'MB-260801-10022', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-08-01 14:30:00', 5),
(24, 24, 1320000.00, 'BANK_TRANSFER', 'CONFIRMED', 'BIDV-260801-10023', 'Khách hàng thanh toán chuyển khoản qua cổng BIDV', '2026-08-01 14:30:00', 6),
(25, 25, 979000.00, 'CASH', 'CONFIRMED', 'CTG-260801-10024', 'Khách hàng thanh toán chuyển khoản qua cổng CTG', '2026-08-01 14:30:00', 5),
(26, 26, 3080000.00, 'BANK_TRANSFER', 'CONFIRMED', 'VCB-260805-10025', 'Khách hàng thanh toán chuyển khoản qua cổng VCB', '2026-08-05 14:30:00', 6),
(27, 27, 4950000.00, 'BANK_TRANSFER', 'CONFIRMED', 'TCB-260901-10026', 'Khách hàng thanh toán chuyển khoản qua cổng TCB', '2026-09-01 14:30:00', 5),
(28, 28, 3850000.00, 'CARD', 'CONFIRMED', 'MB-260901-10027', 'Khách hàng thanh toán chuyển khoản qua cổng MB', '2026-09-01 14:30:00', 6);

-- ----------------------------------------------------------------------------
-- 9. SEED SYSTEM AUDIT LOGS
-- ----------------------------------------------------------------------------
INSERT INTO system_audit_logs (id, entity_name, entity_id, action, old_value, new_value, changed_by, changed_at)
VALUES
(1, 'Customer', '1', 'CREATE', NULL, '{"name":"Công ty CP Công nghệ VinaTech","status":"ACTIVE","type":"ENTERPRISE"}', 2, '2026-05-02 08:30:00'),
(2, 'Subscription', '1', 'CREATE', NULL, '{"customerId":1,"serviceId":1,"billingCycle":"MONTHLY","contractedPrice":4500000}', 2, '2026-05-04 10:30:00'),
(3, 'Invoice', '1', 'CREATE', NULL, '{"invoiceNumber":"INV-2026-0001","status":"DRAFT","totalAmount":4950000}', 5, '2026-05-01 08:00:00'),
(4, 'Invoice', '1', 'ISSUE', '{"status":"DRAFT"}', '{"status":"ISSUED"}', 5, '2026-05-01 08:30:00'),
(5, 'Payment', '1', 'RECONCILE', NULL, '{"invoiceNumber":"INV-2026-0001","amount":4950000,"status":"CONFIRMED"}', 5, '2026-05-01 14:30:00'),
(6, 'Customer', '2', 'CREATE', NULL, '{"name":"Công ty TNHH Logistics An Phát","status":"ACTIVE"}', 3, '2026-05-05 09:15:00'),
(7, 'Service', '2', 'PRICE_UPDATE', '{"price":990000}', '{"price":1200000}', 1, '2026-08-01 10:00:00'),
(8, 'Service', '4', 'PRICE_UPDATE', '{"price":2500000}', '{"price":2800000}', 1, '2026-09-01 11:30:00'),
(9, 'Customer', '24', 'STATUS_CHANGE', '{"status":"ACTIVE"}', '{"status":"SUSPENDED","reason":"Quá hạn thanh toán 60 ngày"}', 5, '2026-08-28 16:00:00'),
(10, 'Customer', '25', 'STATUS_CHANGE', '{"status":"ACTIVE"}', '{"status":"CHURNED","reason":"Thanh lý hợp đồng trước hạn"}', 3, '2026-09-02 10:15:00'),
(11, 'Invoice', '29', 'DUNNING_REMINDER', '{"reminderCount":2}', '{"reminderCount":3,"sentAt":"2026-08-15"}', 5, '2026-08-15 09:00:00'),
(12, 'Invoice', '44', 'CANCEL', '{"status":"ISSUED"}', '{"status":"CANCELLED","notes":"Hủy hóa đơn do thanh lý"}', 5, '2026-08-02 11:00:00'),
(13, 'User', '3', 'CREATE', NULL, '{"email":"linh.sale@billinghub.vn","role":"SALE"}', 1, '2026-05-10 09:30:00'),
(14, 'User', '5', 'CREATE', NULL, '{"email":"mai.ketoan@billinghub.vn","role":"ACCOUNTANT"}', 1, '2026-05-01 08:30:00'),
(15, 'Permission', 'ALL', 'UPDATE_MATRIX', NULL, '{"updatedRole":"SALE","modules":["CRM","SERVICE","INVOICE"]}', 1, '2026-05-01 09:00:00');

-- ----------------------------------------------------------------------------
-- 10. SEED EVENTS & USER EVENTS (SECURITY AUDIT)
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO events (id, type, description)
VALUES
(1, 'LOGIN_ATTEMPT', 'Đăng nhập vào hệ thống'),
(2, 'LOGIN_ATTEMPT_SUCCESS', 'Đăng nhập thành công'),
(3, 'LOGIN_ATTEMPT_FAILURE', 'Đăng nhập thất bại (Sai thông tin)'),
(4, 'PROFILE_UPDATE', 'Cập nhật thông tin tài khoản'),
(5, 'PASSWORD_UPDATE', 'Thay đổi mật khẩu'),
(6, 'MFA_UPDATE', 'Thay đổi cài đặt xác thực 2 bước (MFA)'),
(7, 'ACCOUNT_SETTINGS_UPDATE', 'Cập nhật cài đặt tài khoản');

INSERT INTO user_events (id, user_id, event_id, device, ip_address, created_at)
VALUES
(1, 1, 2, 'Chrome 130 on Windows 11', '118.69.182.10', '2026-11-04 07:00:00'),
(2, 2, 2, 'Edge 128 on Windows 10', '14.161.42.88', '2026-11-04 07:15:00'),
(3, 3, 2, 'Safari 18 on macOS Sequoia', '123.30.50.21', '2026-11-04 07:20:00'),
(4, 4, 2, 'Chrome 129 on Windows 11', '115.79.20.15', '2026-11-04 07:30:00'),
(5, 5, 2, 'Chrome 130 on Windows 10', '118.69.182.12', '2026-11-04 07:45:00'),
(6, 6, 2, 'Firefox 131 on Windows 11', '14.161.42.90', '2026-11-04 08:00:00'),
(7, 7, 2, 'Safari 18 on iPhone 16 Pro', '171.244.10.88', '2026-11-04 08:15:00'),
(8, 2, 1, 'Edge 128 on Windows 10', '14.161.42.88', '2026-11-04 07:14:50'),
(9, 3, 1, 'Safari 18 on macOS Sequoia', '123.30.50.21', '2026-11-04 07:19:40'),
(10, 4, 3, 'Chrome 129 on Android 15', '115.79.20.99', '2026-11-03 21:10:00'),
(11, 4, 2, 'Chrome 129 on Android 15', '115.79.20.99', '2026-11-03 21:11:00'),
(12, 1, 4, 'Chrome 130 on Windows 11', '118.69.182.10', '2026-11-02 16:30:00'),
(13, 5, 2, 'Chrome 130 on Windows 10', '118.69.182.12', '2026-11-03 08:00:00'),
(14, 6, 2, 'Firefox 131 on Windows 11', '14.161.42.90', '2026-11-03 08:15:00'),
(15, 1, 2, 'Chrome 130 on Windows 11', '118.69.182.10', '2026-11-03 07:30:00');

SET FOREIGN_KEY_CHECKS = 1;
COMMIT;
