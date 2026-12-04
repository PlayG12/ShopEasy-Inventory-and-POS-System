-- 为武昌五金杂货店配置商品：沿用汉阳五金杂货店的标准商品
SET @store_wuchang = (SELECT id FROM store WHERE code = 'STORE-002');
SET @store_hanyang = (SELECT id FROM store WHERE code = 'STORE-004');

INSERT INTO product (store_id, sku, barcode, name, category_id, unit, purchase_price, sale_price, stock, warning_stock, status, remark)
SELECT @store_wuchang, sku, barcode, name, category_id, unit, purchase_price, sale_price, stock, warning_stock, status, remark
FROM product
WHERE store_id = @store_hanyang;
