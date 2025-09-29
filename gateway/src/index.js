const express = require('express');
const cors = require('cors');
const { createProxyMiddleware } = require('http-proxy-middleware');
require('dotenv').config();

const app = express();

const corsOptions = {
    origin: process.env.CORS_ORIGIN || 'http://localhost:3006',
    methods: ['GET', 'POST', 'PUT', 'DELETE', 'OPTIONS'],
    allowedHeaders: ['Content-Type', 'Authorization'],
    credentials: true
};
app.use(cors(corsOptions));

// Proxy routes
app.use('/orders', createProxyMiddleware({
    target: process.env.ORDER_SERVICE_URL,
    changeOrigin: true,
    pathRewrite: { '^/orders': '' }
}));

app.use('/cart', createProxyMiddleware({
    target: process.env.CART_SERVICE_URL,
    changeOrigin: true,
    pathRewrite: { '^/cart': '' }
}));

app.use('/auth', createProxyMiddleware({
    target: process.env.AUTH_SERVICE_URL,
    changeOrigin: true,
    pathRewrite: { '^/auth': '' }
}));

app.use('/products', createProxyMiddleware({
    target: process.env.PRODUCT_SERVICE_URL,
    changeOrigin: true,
    pathRewrite: { '^/products': '' }
}));

app.use('/email', createProxyMiddleware({
    target: process.env.EMAIL_SERVICE_URL,
    changeOrigin: true,
    pathRewrite: { '^/email': '' }
}));

// Error handling
app.use((err, req, res, next) => {
    console.error(err.stack);
    res.status(500).json({ status: 'ERROR', message: 'Internal server error' });
});

// Start server
const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
  console.log(`Gateway running on port ${PORT}`);
});
