
import api from '../api/axios';

export const getProducts = async () => {
  const response = await api.get('/api/products');
  return response.data;
};

export const getProductById = async (id) => {
  if (!id) {
    throw new Error('Product ID is required');
  }

  const response = await api.get(`/api/products/${encodeURIComponent(id)}`);
  return response.data;
};

export const createProduct = async (productData) => {
  const response = await api.post('/api/products', productData);
  return response.data;
};

export const updateProduct = async (id, productData) => {
  if (!id) {
    throw new Error('Product ID is required');
  }

  const response = await api.put(
    `/api/products/${encodeURIComponent(id)}`,
    productData
  );

  return response.data;
};

export const deleteProduct = async (id) => {
  if (!id) {
    throw new Error('Product ID is required');
  }

  await api.delete(`/api/products/${encodeURIComponent(id)}`);
};

export const getProductBranches = async () => {
  const response = await api.get('/api/branches');
  return response.data;
};
