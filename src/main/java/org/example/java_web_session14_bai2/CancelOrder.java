package org.example.java_web_session14_bai2;

import org.hibernate.Session;
import org.hibernate.Transaction;

public void cancelOrder(Long orderId) {
    Session session = HibernateUtils.getSessionFactory().openSession();
    Transaction tx = null;

    try {
        // 1. Bắt đầu transaction
        tx = session.beginTransaction();

        Order order = session.get(Order.class, orderId);

        // 2. Validate nghiệp vụ
        if (order == null) {
            throw new Exception("Đơn hàng không tồn tại!");
        }

        // 3. Hủy đơn
        order.setStatus("CANCELLED");
        session.update(order);

        // 4. Hoàn kho
        Product product = session.get(Product.class, order.getProductId());

        if (product == null) {
            throw new Exception("Sản phẩm không tồn tại!");
        }

        product.setStock(product.getStock() + order.getQuantity());
        session.update(product);

        // 5. Commit nếu tất cả OK
        tx.commit();

    } catch (Exception e) {
        System.out.println("Lỗi: " + e.getMessage());

        // 6. Rollback nếu có lỗi
        if (tx != null) {
            tx.rollback();
        }

    } finally {
        session.close();
    }
}


//Vì sao vẫn bị “CANCELLED” dù hoàn kho lỗi?
//Do hệ thống đang chạy kiểu auto-commit ngầm định / không có Transaction rõ ràng.

//Luồng thực tế:
//Lấy Order
//order.setStatus("CANCELLED")
//session.update(order)
//-> Hibernate đánh dấu dirty
//Sang bước hoàn kho:
//Product product = session.get(Product.class, order.getProductId());
//-? Nếu order.getProductId() = null ⇒ lỗi (NullPointer / DB lỗi)
//
//Exception xảy ra -> nhảy vào catch
//
//Nhưng trước đó:
//Hibernate có thể đã flush UPDATE Order xuống DB
//Vì không có Transaction để rollback
//Kết quả sai
//Đơn hàng: CANCELLED
//Kho: không được hoàn lại
//Thiệt hại thực tế
//Mất hàng trong kho (stock bị thiếu)
//Sai lệch tồn kho


//Thiếu 3 thứ quan trọng:
// beginTransaction()
//commit()
//rollback()
//-> Vi phạm Atomicity (ACID)
