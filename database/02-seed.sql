USE catalog_db;

INSERT INTO categories (name)
SELECT * FROM (
    SELECT 'Bardak' AS name
    UNION ALL SELECT 'Fincan'
    UNION ALL SELECT 'Servis'
) AS seed_categories
WHERE NOT EXISTS (
    SELECT 1 FROM categories c WHERE c.name = seed_categories.name
);

INSERT INTO products (
    sku,
    name,
    price,
    brand,
    material,
    color,
    short_description,
    long_description,
    active,
    category_id
)
SELECT
    'BRD-001',
    '6''lı Cam Su Bardağı Seti',
    249.90,
    'Evora',
    'Cam',
    'Şeffaf',
    'Günlük kullanıma uygun 6''lı bardak seti',
    'Kafe, restoran ve ev kullanımı için uygun şık bardak seti.',
    b'1',
    c.id
FROM categories c
WHERE c.name = 'Bardak'
  AND NOT EXISTS (SELECT 1 FROM products p WHERE p.sku = 'BRD-001');

INSERT INTO product_images (image_url, display_order, product_id)
SELECT
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=1200&q=80',
    1,
    p.id
FROM products p
WHERE p.sku = 'BRD-001'
  AND NOT EXISTS (
      SELECT 1
      FROM product_images pi
      WHERE pi.product_id = p.id
        AND pi.display_order = 1
  );
