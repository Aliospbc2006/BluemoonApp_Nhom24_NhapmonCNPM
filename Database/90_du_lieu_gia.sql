-- [S1-T26] DỮ LIỆU GIẢ để trình diễn. Mọi tên, số điện thoại, số căn hộ trong file này đều là bịa đặt,
-- không phải dữ liệu thật của cư dân. KHÔNG thay bằng dữ liệu thật.
-- Chỉ nạp khi chưa có hộ gia đình nào (xem SchemaLoader.loadDemoData). Không tạo tài khoản (mật khẩu không nằm trong repo).

INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES ('A-101', 'Nguyễn Văn Mẫu', 72.50, '0900000001');
INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES ('A-102', 'Trần Thị Thử', 65.00, '0900000002');
INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES ('B-201', 'Lê Văn Giả', 90.00, '0900000003');
INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES ('B-202', 'Phạm Thị Ví Dụ', 58.75, '0900000004');
INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES ('C-301', 'Hoàng Văn Trống', 110.00, '0900000005');

INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Nguyễn Văn Mẫu', '1980-03-12', 'MALE', 'Chủ hộ', '001080000001' FROM households WHERE apartment_number = 'A-101';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Lê Thị Mẫu', '1983-07-21', 'FEMALE', 'Vợ', NULL FROM households WHERE apartment_number = 'A-101';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Nguyễn Minh Mẫu', '2010-09-05', 'MALE', 'Con', NULL FROM households WHERE apartment_number = 'A-101';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Trần Thị Thử', '1975-01-30', 'FEMALE', 'Chủ hộ', '001175000002' FROM households WHERE apartment_number = 'A-102';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Trần Văn Thử', '2001-11-11', 'MALE', 'Con', '001201000003' FROM households WHERE apartment_number = 'A-102';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Lê Văn Giả', '1969-05-02', 'MALE', 'Chủ hộ', '001069000004' FROM households WHERE apartment_number = 'B-201';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Lê Thị Giả', '1972-12-19', 'FEMALE', 'Vợ', NULL FROM households WHERE apartment_number = 'B-201';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Lê Văn Con Giả', '2005-04-08', 'MALE', 'Con', NULL FROM households WHERE apartment_number = 'B-201';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Phạm Thị Ví Dụ', '1990-08-15', 'FEMALE', 'Chủ hộ', '001190000005' FROM households WHERE apartment_number = 'B-202';
INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, 'Phạm Văn Cháu Ví Dụ', '2026-06-10', 'MALE', 'Con', NULL FROM households WHERE apartment_number = 'B-202';

-- Biến động mẫu: một người đã chuyển đi, một người sắp chuyển đi (ngày tương lai), một em bé sinh ra.
INSERT INTO movements (resident_id, movement_type, effective_date, note, recorded_by) SELECT id, 'DEPART', '2026-09-01', 'Dữ liệu giả: chuyển đi', 'demo' FROM residents WHERE full_name = 'Trần Văn Thử';
INSERT INTO movements (resident_id, movement_type, effective_date, note, recorded_by) SELECT id, 'DEPART', '2026-12-20', 'Dữ liệu giả: dự kiến chuyển đi (ngày tương lai)', 'demo' FROM residents WHERE full_name = 'Lê Văn Con Giả';
INSERT INTO movements (resident_id, movement_type, effective_date, note, recorded_by) SELECT id, 'BIRTH', '2026-06-10', 'Dữ liệu giả: sinh', 'demo' FROM residents WHERE full_name = 'Phạm Văn Cháu Ví Dụ';

-- Tạm trú / tạm vắng mẫu: một đợt đã hết hạn, một đợt đang hiệu lực.
INSERT INTO temporary_periods (resident_id, period_type, start_date, end_date, reason) SELECT id, 'TEMP_ABSENCE', '2026-08-01', '2026-09-30', 'Dữ liệu giả: đi công tác' FROM residents WHERE full_name = 'Lê Thị Mẫu';
INSERT INTO temporary_periods (resident_id, period_type, start_date, end_date, reason) SELECT id, 'TEMP_RESIDENCE', '2026-10-15', '2027-01-15', 'Dữ liệu giả: ở nhờ người thân' FROM residents WHERE full_name = 'Lê Văn Con Giả';
