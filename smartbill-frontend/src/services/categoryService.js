
import api from '../api/axios';

export const getCategories = async () => {
  const response = await api.get('/api/categories');
  return response.data;
};

export const getCategoryById = async (id) => {
  if (!id) throw new Error('Category ID is required');

  const response = await api.get(`/api/categories/${encodeURIComponent(id)}`);
  return response.data;
};

export const createCategory = async (categoryData) => {
  const response = await api.post('/api/categories', categoryData);
  return response.data;
};

export const updateCategory = async (id, categoryData) => {
  if (!id) throw new Error('Category ID is required');

  const response = await api.put(`/api/categories/${encodeURIComponent(id)}`, categoryData);
  return response.data;
};

export const deleteCategory = async (id) => {
  if (!id) throw new Error('Category ID is required');

  await api.delete(`/api/categories/${encodeURIComponent(id)}`);
};
