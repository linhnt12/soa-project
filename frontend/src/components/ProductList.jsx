import { useState, useEffect, useContext } from "react";
import { useNavigate } from "react-router-dom";
import { AuthContext } from "../context/authContext";
import { ShoppingCart } from "lucide-react";
import apiService from "../apiService";

const ProductList = () => {
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cartItems, setCartItems] = useState({});
  const { user, token } = useContext(AuthContext);
  const navigate = useNavigate();

  useEffect(() => {
    fetchProducts();
  }, []);

  const fetchProducts = async () => {
    try {
      const response = await apiService.getAllProducts();
      setProducts(response.data);
    } catch (err) {
      setError("Không thể tải sản phẩm");
    } finally {
      setLoading(false);
    }
  };

  const handleQuantityChange = (productId, quantity) => {
    setCartItems({
      ...cartItems,
      [productId]: Math.max(0, quantity),
    });
  };

  const addToCart = async () => {
    if (!user || !token) {
      navigate("/login");
      return;
    }

    const items = Object.entries(cartItems)
      .filter(([_, quantity]) => quantity > 0)
      .map(([productId, quantity]) => ({
        productId: parseInt(productId),
        quantity,
      }));

    if (items.length === 0) {
      alert("Vui lòng chọn ít nhất một sản phẩm");
      return;
    }

    try {
      await apiService.addToCart(items);
      navigate("/cart");
    } catch (err) {
      setError(err.response?.data?.message || "Không thể thêm sản phẩm vào giỏ hàng");
    }
  };

  if (loading)
    return <div className="text-center py-10">Đang tải sản phẩm...</div>;
  if (error)
    return <div className="text-center py-10 text-red-500">{error}</div>;

  return (
    <div className="container mx-auto mt-8">
      <div className="flex justify-between items-center mb-6">
        <h2 className="text-2xl font-bold">Sản phẩm</h2>
        {Object.values(cartItems).some((qty) => qty > 0) && (
          <button
            onClick={addToCart}
            className="flex items-center bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700"
          >
            <ShoppingCart className="mr-2" size={20} />
            Thêm vào giỏ hàng
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
        {products.map((product) => (
          <div
            key={product.id}
            className="bg-white rounded-lg shadow-md overflow-hidden hover:shadow-lg transition-shadow"
          >
            <div className="p-6 flex">
              {/* Hình ảnh bên trái */}
              <div className="flex-shrink-0 mr-4">
                <img
                  src={product.imageUrl || "https://via.placeholder.com/100"} 
                  alt={product.name}
                  className="w-24 h-24 object-cover rounded"
                  onError={(e) => (e.target.src = "https://via.placeholder.com/100")} 
                />
              </div>
              {/* Nội dung bên phải */}
              <div className="flex-1">
                <h3 className="text-xl font-semibold mb-2">{product.name}</h3>
                <p className="text-gray-700 mb-2">
                  Giá: {product.price.toLocaleString()} VND
                </p>
                <p className="text-gray-600 mb-4">Tồn kho: {product.stock}</p>

                <div className="flex items-center justify-between">
                  <div className="flex items-center">
                    <button
                      onClick={() =>
                        handleQuantityChange(
                          product.id,
                          (cartItems[product.id] || 0) - 1
                        )
                      }
                      className="bg-gray-200 px-3 py-1 rounded-l"
                      disabled={!cartItems[product.id]}
                    >
                      -
                    </button>
                    <input
                      type="number"
                      min="0"
                      max={product.stock}
                      value={cartItems[product.id] || 0}
                      onChange={(e) =>
                        handleQuantityChange(product.id, parseInt(e.target.value))
                      }
                      className="w-16 text-center border-t border-b"
                    />
                    <button
                      onClick={() =>
                        handleQuantityChange(
                          product.id,
                          (cartItems[product.id] || 0) + 1
                        )
                      }
                      className="bg-gray-200 px-3 py-1 rounded-r"
                      disabled={cartItems[product.id] >= product.stock}
                    >
                      +
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

export default ProductList;