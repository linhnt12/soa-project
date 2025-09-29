import { useState, useEffect, useContext } from "react";
import { useNavigate } from "react-router-dom";
import { AuthContext } from "../context/authContext";
import apiService from "../apiService";

const Cart = () => {
  const [cart, setCart] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [orderLoading, setOrderLoading] = useState(false);
  const { user, token } = useContext(AuthContext);
  const navigate = useNavigate();

  useEffect(() => {
    if (!user) {
      navigate("/login");
      return;
    }

    fetchCart();
  }, [user, navigate]);

  const fetchCart = async () => {
    try {
      const response = await apiService.getUserCart(user.id);
      setCart(response.data);
    } catch (err) {
      setError("Không thể tải giỏ hàng");
    } finally {
      setLoading(false);
    }
  };

  const handlePlaceOrder = async () => {
    if (!cart || !cart.items || cart.items.length === 0) {
      setError("Giỏ hàng của bạn trống");
      return;
    }

    setOrderLoading(true);
    try {
      const response = await apiService.placeOrder();
      localStorage.setItem("lastOrder", JSON.stringify(response.data));
      navigate("/order-success");
    } catch (err) {
      setError(err.response?.data?.message || "Không thể đặt hàng");
    } finally {
      setOrderLoading(false);
    }
  };

  if (loading) return <div className="text-center py-10">Đang tải giỏ hàng...</div>;
  if (error)
    return <div className="text-center py-10 text-red-500">{error}</div>;
  if (!cart || !cart.items || cart.items.length === 0) {
    return <div className="text-center py-10">Giỏ hàng của bạn trống</div>;
  }

  const totalAmount = cart.items.reduce(
    (sum, item) => sum + item.quantity * item.price,
    0
  );

  return (
    <div className="container mx-auto mt-8">
      <h2 className="text-2xl font-bold mb-6">Giỏ hàng của bạn</h2>

      <div className="bg-white rounded-lg shadow-md p-6 mb-6">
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
            {cart.items.map((item) => (
              <tr key={item.productId} className="border-b">
                <td className="py-4">
                  <div className="flex items-center">
                    <img
                      src={item.imageUrl || "https://via.placeholder.com/40"} 
                      alt={item.productName}
                      className="w-25 h-25 object-cover rounded mr-4"
                      onError={(e) => (e.target.src = "https://via.placeholder.com/40")}
                    />
                    <span>{item.productName}</span>
                  </div>
                </td>
                <td className="text-center py-4">
                  {item.price.toLocaleString()} VND
                </td>
                <td className="text-center py-4">{item.quantity}</td>
                <td className="text-right py-4">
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

      <div className="text-right">
        <button
          onClick={handlePlaceOrder}
          disabled={orderLoading}
          className="bg-blue-600 text-white px-6 py-2 rounded-lg hover:bg-blue-700 disabled:opacity-50"
        >
          {orderLoading ? "Đang xử lý..." : "Đặt hàng"}
        </button>
      </div>
    </div>
  );
};

export default Cart;