import { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { CheckCircle } from "lucide-react";

const OrderSuccess = () => {
  const [order, setOrder] = useState(null);

  useEffect(() => {
    const orderData = localStorage.getItem("lastOrder");
    if (orderData) {
      const parsedOrder = JSON.parse(orderData);
      setOrder(parsedOrder);
    }
  }, []);

  if (!order) {
    return (
      <div className="text-center py-10">
        <p>Không tìm thấy thông tin đơn hàng</p>
        <Link
          to="/products"
          className="text-blue-600 hover:underline mt-4 inline-block"
        >
          Đi tới Sản phẩm
        </Link>
      </div>
    );
  }

  const totalAmount = order.items.reduce(
    (sum, item) => sum + item.quantity * item.price,
    0
  );

  return (
    <div className="container mx-auto mt-8 max-w-2xl">
      <div className="bg-white rounded-lg shadow-md p-6">
        <div className="text-center mb-6">
          <CheckCircle size={64} className="mx-auto text-green-500 mb-4" />
          <h2 className="text-2xl font-bold text-green-600">
            Đặt hàng thành công!
          </h2>
          <p className="text-gray-600">Cảm ơn bạn đã đặt hàng</p>
        </div>

        <div className="border-t border-b py-4 mb-6">
          <h3 className="text-xl font-semibold mb-4">Chi tiết đơn hàng</h3>
          <p>
            <span className="font-medium">Mã đơn hàng:</span> {order.id}
          </p>
          <p>
            <span className="font-medium">Ngày đặt hàng:</span>{" "}
            {new Date(order.orderDate).toLocaleString()}
          </p>
          <p>
            <span className="font-medium">Trạng thái:</span> {order.status}
          </p>
        </div>

        <div className="mb-6">
          <h3 className="text-xl font-semibold mb-4">Thông tin khách hàng</h3>
          <p>
            <span className="font-medium">Tên:</span> {order.customerName}
          </p>
          <p>
            <span className="font-medium">Email:</span> {order.customerEmail}
          </p>
          <p>
            <span className="font-medium">Số điện thoại:</span> {order.customerPhone}
          </p>
          <p>
            <span className="font-medium">Địa chỉ:</span>{" "}
            {order.customerAddress}
          </p>
        </div>

        <div className="mb-6">
          <h3 className="text-xl font-semibold mb-4">Sản phẩm trong đơn hàng</h3>
          <table className="w-full">
            <thead>
              <tr className="border-b">
                <th className="text-left py-2">Sản phẩm</th>
                <th className="text-center py-2">Giá</th>
                <th className="text-center py-2">Số lượng</th>
                <th className="text-right py-2">Tổng phụ</th>
              </tr>
            </thead>
            <tbody>
              {order.items.map((item) => (
                <tr key={item.productId} className="border-b">
                  <td className="py-2">
                    <div className="flex items-center">
                      <img
                        src={item.imageUrl || "https://via.placeholder.com/40"} 
                        alt={item.productName}
                        className="w-20 h-20 object-cover rounded mr-4"
                        onError={(e) => (e.target.src = "https://via.placeholder.com/40")} 
                      />
                      <span>{item.productName}</span>
                    </div>
                  </td>
                  <td className="text-center py-2">
                    {item.price.toLocaleString()} VND
                  </td>
                  <td className="text-center py-2">{item.quantity}</td>
                  <td className="text-right py-2">
                    {(item.price * item.quantity).toLocaleString()} VND
                  </td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td colSpan="3" className="text-right font-bold py-4">
                  Tổng cộng:
                </td>
                <td className="text-right font-bold py-4">
                  {totalAmount.toLocaleString()} VND
                </td>
              </tr>
            </tfoot>
          </table>
        </div>

        <div className="text-center">
          <Link
            to="/products"
            className="bg-blue-600 text-white px-6 py-2 rounded-lg hover:bg-blue-700 inline-block"
          >
            Tiếp tục mua sắm
          </Link>
        </div>
      </div>
    </div>
  );
};

export default OrderSuccess;