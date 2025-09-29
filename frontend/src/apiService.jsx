import axios from "axios";

const BASE_URL = "http://localhost:3000";

const axiosInstance = axios.create({
  baseURL: BASE_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
  },
});

let authToken = null;

export const setAuthToken = (token) => {
  authToken = token;
};

axiosInstance.interceptors.request.use(
  (config) => {
    if (authToken) {
      config.headers.Authorization = `Bearer ${authToken}`;
    } else {
      delete config.headers.Authorization;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosInstance.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 400) {
    } else if (error.response?.status === 401) {
      setAuthToken(null);
    }
    return Promise.reject(error);
  }
);

const apiService = {
  register: (userData) => axiosInstance.post("/auth/register", userData),
  login: (credentials) => axiosInstance.post("/auth/login", credentials),
  validateToken: (token) => {
    setAuthToken(token); 
    return axiosInstance.get("/auth/validate");
  },

  getAllProducts: () => axiosInstance.get("/products"),
  getProductById: (id) => axiosInstance.get(`/products/${id}`),
  createProduct: (productData) => axiosInstance.post("/products", productData),

  addToCart: (items) => {
    const payload = { items: Array.isArray(items) ? items : [items] };
    return axiosInstance.post("/cart/add", payload);
  },
  getUserCart: (userId) => axiosInstance.get(`/cart/${userId}`),

  placeOrder: () => axiosInstance.post("/orders/place", {}),
};

export default apiService;