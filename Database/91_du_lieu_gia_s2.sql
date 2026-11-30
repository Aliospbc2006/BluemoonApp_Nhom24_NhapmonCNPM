-- >>> [S2-T01][S2-T05] bắt đầu: dữ liệu giả khoản thu và phiên bản đơn giá (Sprint 2)
-- [S2-T01][S2-T05] DỮ LIỆU GIẢ để trình diễn Sprint 2 (nạp ngay sau 90_du_lieu_gia.sql trong SchemaLoader.loadDemoData).
-- Mọi tên khoản thu và số tiền ở đây là bịa đặt, không phải quyết định thu phí thật của Ban quản trị. Các khối sau (khoản phải thu,
-- thanh toán...) thêm dữ liệu giả của mình vào CUỐI file này, sau các dòng của khoản thu.
-- Cột name_key / period_key là tên và kỳ viết thường (dùng chống trùng).

INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('Phí quản lý', 'phí quản lý', 'MANDATORY', '11/2026', '11/2026', 'PER_M2', 7000.00, '2026-11-30', 'ACTIVE', 'demo');
INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('Phí dịch vụ', 'phí dịch vụ', 'MANDATORY', '11/2026', '11/2026', 'PER_M2', 5000.00, '2026-11-30', 'ACTIVE', 'demo');
INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('Phí gửi xe', 'phí gửi xe', 'MANDATORY', '11/2026', '11/2026', 'FIXED', 120000.00, '2026-11-15', 'ACTIVE', 'demo');
INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('Quỹ từ thiện', 'quỹ từ thiện', 'VOLUNTARY', 'Đợt Tết 2027', 'đợt tết 2027', NULL, NULL, '2027-01-20', 'ACTIVE', 'demo');
INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('Phí quản lý', 'phí quản lý', 'MANDATORY', '10/2026', '10/2026', 'PER_M2', 6500.00, '2026-10-31', 'INACTIVE', 'demo');

-- Phiên bản đơn giá: Phí quản lý 11/2026 đã đổi từ 6.500 đ/m² lên 7.000 đ/m² (đơn giá cũ vẫn được giữ lại).
INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, 6500.00, '2026-09-01 08:00:00', 'demo' FROM fees WHERE name_key = 'phí quản lý' AND period_key = '11/2026';
INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, 7000.00, '2026-11-01 08:00:00', 'demo' FROM fees WHERE name_key = 'phí quản lý' AND period_key = '11/2026';
INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, 5000.00, '2026-09-01 08:00:00', 'demo' FROM fees WHERE name_key = 'phí dịch vụ' AND period_key = '11/2026';
INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, 120000.00, '2026-09-01 08:00:00', 'demo' FROM fees WHERE name_key = 'phí gửi xe' AND period_key = '11/2026';
INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, 6500.00, '2026-09-01 08:00:00', 'demo' FROM fees WHERE name_key = 'phí quản lý' AND period_key = '10/2026';
-- <<< [S2-T01][S2-T05] kết thúc

-- >>> [S2-T10][S2-T14] bắt đầu: dữ liệu giả khoản phải thu (Phí dịch vụ 11/2026 đã sinh sẵn cho mọi hộ; Phí quản lý 11/2026 CHƯA sinh để trình diễn việc sinh)
-- [S2-T10][S2-T14] DỮ LIỆU GIẢ khoản phải thu. Số tiền = diện tích x 5.000 đ/m2 (đơn giá ghi trong phiên bản đơn giá ở trên), diện tích và đơn giá được CHỤP vào từng dòng
-- đúng như ReceivableService.generate làm; mọi diện tích của hộ giả nhân 5.000 đều ra số nguyên đồng nên ROUND(..., 0) không đổi giá trị.
INSERT INTO receivables (household_id, fee_id, period_label, period_key, calc_basis, area_m2, unit_price, rounding_rule, amount_due, created_by) SELECT h.id, f.id, f.period_label, f.period_key, 'PER_M2', h.area_m2, 5000.00, 'VND_HALF_UP', ROUND(h.area_m2 * 5000.00, 0), 'demo' FROM households h CROSS JOIN fees f WHERE f.name_key = 'phí dịch vụ' AND f.period_key = '11/2026';
-- <<< [S2-T10][S2-T14] kết thúc

