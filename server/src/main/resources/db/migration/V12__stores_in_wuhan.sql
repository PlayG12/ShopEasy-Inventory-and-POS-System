-- 所有门店迁至武汉，并按「地区 + 类型」命名
UPDATE store
SET name = '江汉食品店',
    phone = '027-00000001',
    address = '武汉市江汉区江汉路 88 号'
WHERE code = 'STORE-001';

UPDATE store
SET name = '武昌五金杂货店',
    phone = '027-00000002',
    address = '武汉市武昌区中南路 66 号'
WHERE code = 'STORE-002';

-- 新增一家食品店和一家五金杂货店
INSERT INTO store (name, code, phone, address, status) VALUES
    ('洪山食品店', 'STORE-003', '027-00000003', '武汉市洪山区珞喻路 100 号', 1),
    ('汉阳五金杂货店', 'STORE-004', '027-00000004', '武汉市汉阳区汉阳大道 200 号', 1);
