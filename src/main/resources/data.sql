-- ===== Seed data: 10 pet shop products =====
-- Dung INSERT IGNORE ket hop ID cung. Neu bang da co ID nay thi se bi bo qua (khong gay loi).

INSERT IGNORE INTO products (id, name, description, price, image, stock) VALUES
(1, 'Royal Canin Dog Food 3kg', 'Thuc an hat cao cap Royal Canin danh cho cho truong thanh, ho tro tieu hoa va long bong muot.', 450000.00, 'https://placehold.co/400x400?text=Royal+Canin+Dog', 50),
(2, 'Whiskas Cat Food 1.2kg', 'Thuc an hat Whiskas vi ca ngu danh cho meo truong thanh, giau protein va omega.', 120000.00, 'https://placehold.co/400x400?text=Whiskas+Cat', 80),
(3, 'Pedigree Puppy Food 1.5kg', 'Thuc an Pedigree danh rieng cho cho con, bo sung canxi va DHA giup phat trien xuong va nao.', 180000.00, 'https://placehold.co/400x400?text=Pedigree+Puppy', 35),
(4, 'Vong co chong ve ran cho cho', 'Vong co chong ve, ran, bo chet hieu qua trong 8 thang, an toan cho thu cung.', 95000.00, 'https://placehold.co/400x400?text=Flea+Collar', 100),
(5, 'Long van chuyen thu cung size M', 'Long nhua cao cap co cua sat, thoang khi, phu hop cho cho meo duoi 8kg.', 350000.00, 'https://placehold.co/400x400?text=Pet+Carrier', 20),
(6, 'Bat an inox chong lat', 'Bat an inox 2 lop chong lat, de cao su chong truot, dung tich 500ml.', 65000.00, 'https://placehold.co/400x400?text=Steel+Bowl', 150),
(7, 'Sua tam SOS cho cho meo 530ml', 'Sua tam SOS khu mui, diet khuan, giu long mem mai va thom lau.', 110000.00, 'https://placehold.co/400x400?text=SOS+Shampoo', 60),
(8, 'Do choi bong tennis cho cho', 'Set 3 bong tennis cao su an toan, giup cho van dong va giam stress.', 45000.00, 'https://placehold.co/400x400?text=Tennis+Balls', 200),
(9, 'Cat ve sinh cho meo 5L', 'Cat bentonite sieu von cuc, khu mui tot, it bui, an toan cho meo.', 75000.00, 'https://placehold.co/400x400?text=Cat+Litter', 90),
(10, 'Day dat tu dong cho cho 5m', 'Day dat tu dong co rut, dai 5m, khoa an toan, phu hop cho cho duoi 20kg.', 220000.00, 'https://placehold.co/400x400?text=Retractable+Leash', 0);
