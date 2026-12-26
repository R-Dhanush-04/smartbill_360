
import { useEffect, useMemo, useState } from 'react';
import { motion } from 'framer-motion';
import {
  Package,
  Plus,
  Search,
  Pencil,
  Trash2,
  RefreshCw,
  Barcode,
  Boxes,
  AlertCircle,
} from 'lucide-react';

import ProductForm from '../components/products/ProductForm';

import {
  getProducts,
  getProductBranches,
  createProduct,
  updateProduct,
  deleteProduct,
} from '../services/productService';

import '../styles/products.css';

const formatCurrency = (value) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value) || 0);

const getErrorMessage = (error) =>
  error?.response?.data?.message ||
  error?.response?.data?.error ||
  error?.message ||
  'Something went wrong. Please try again.';

export default function ProductPage() {
  const [products, setProducts] = useState([]);
  const [branches, setBranches] = useState([]);

  const [search, setSearch] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [formOpen, setFormOpen] = useState(false);
  const [selectedProduct, setSelectedProduct] = useState(null);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Used by Refresh, Save and Delete actions.
  const loadData = async () => {
    setLoading(true);
    setError('');

    try {
      const [productData, branchData] = await Promise.all([
        getProducts(),
        getProductBranches(),
      ]);

      setProducts(Array.isArray(productData) ? productData : []);

      setBranches(
        Array.isArray(branchData)
          ? branchData.filter((branch) => branch?.active !== false)
          : []
      );
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  // Initial data loading.
  useEffect(() => {
    let active = true;

    const fetchData = async () => {
      setLoading(true);
      setError('');

      try {
        const [productData, branchData] = await Promise.all([
          getProducts(),
          getProductBranches(),
        ]);

        if (!active) return;

        setProducts(Array.isArray(productData) ? productData : []);

        setBranches(
          Array.isArray(branchData)
            ? branchData.filter((branch) => branch?.active !== false)
            : []
        );
      } catch (err) {
        if (active) {
          setError(getErrorMessage(err));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchData();

    return () => {
      active = false;
    };
  }, []);

  const filteredProducts = useMemo(() => {
    const query = search.trim().toLowerCase();

    if (!query) {
      return products;
    }

    return products.filter((product) =>
      [
        product.name,
        product.sku,
        product.barcode,
        product.hsnCode,
      ].some((value) =>
        String(value || '').toLowerCase().includes(query)
      )
    );
  }, [products, search]);

  const totalProducts = products.length;

  const totalStock = products.reduce(
    (total, product) =>
      total + (Number(product.quantity) || 0),
    0
  );

  const productsWithBarcode = products.filter(
    (product) => Boolean(product.barcode)
  ).length;

  const openCreateForm = () => {
    setSelectedProduct(null);
    setError('');
    setSuccess('');
    setFormOpen(true);
  };

  const openEditForm = (product) => {
    setSelectedProduct(product);
    setError('');
    setSuccess('');
    setFormOpen(true);
  };

  const handleSave = async (payload) => {
    setSaving(true);
    setError('');
    setSuccess('');

    try {
      if (selectedProduct) {
        await updateProduct(selectedProduct.id, payload);
        setSuccess('Product updated successfully.');
      } else {
        await createProduct(payload);
        setSuccess('Product created successfully.');
      }

      setFormOpen(false);
      setSelectedProduct(null);

      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (product) => {
    const confirmed = window.confirm(
      `Are you sure you want to deactivate "${product.name}"?`
    );

    if (!confirmed) {
      return;
    }

    setError('');
    setSuccess('');

    try {
      await deleteProduct(product.id);

      setSuccess('Product deactivated successfully.');

      await loadData();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <motion.div
      className="product-page"
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.25 }}
    >
      <div className="product-page-header">
        <div>
          <span className="product-eyebrow">
            INVENTORY MANAGEMENT
          </span>

          <h1 className="sb-page-title">Products</h1>

          <p className="sb-muted">
            Manage your products, pricing, barcode and GST details.
          </p>
        </div>

        <div className="product-header-actions">
          <button
            type="button"
            className="sb-secondary-button"
            onClick={loadData}
            disabled={loading}
          >
            <RefreshCw
              size={16}
              className={loading ? 'product-spin' : ''}
            />
            Refresh
          </button>

          <button
            type="button"
            className="sb-primary-button"
            onClick={openCreateForm}
          >
            <Plus size={17} />
            Add Product
          </button>
        </div>
      </div>

      {error && (
        <div className="product-alert product-alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>

          <button
            type="button"
            onClick={() => setError('')}
            aria-label="Dismiss error"
          >
            ×
          </button>
        </div>
      )}

      {success && (
        <div className="product-alert product-alert-success" role="status">
          <span>{success}</span>

          <button
            type="button"
            onClick={() => setSuccess('')}
            aria-label="Dismiss message"
          >
            ×
          </button>
        </div>
      )}

      <div className="product-stats-grid">
        <div className="product-stat-card stat-lavender">
          <span className="product-stat-icon">
            <Package size={20} />
          </span>

          <div>
            <p>Total products</p>
            <strong>{loading ? '—' : totalProducts}</strong>
          </div>
        </div>

        <div className="product-stat-card stat-mint">
          <span className="product-stat-icon">
            <Boxes size={20} />
          </span>

          <div>
            <p>Total branch stock</p>
            <strong>
              {loading ? '—' : totalStock.toLocaleString('en-IN')}
            </strong>
          </div>
        </div>

        <div className="product-stat-card stat-peach">
          <span className="product-stat-icon">
            <Barcode size={20} />
          </span>

          <div>
            <p>Products with barcode</p>
            <strong>{loading ? '—' : productsWithBarcode}</strong>
          </div>
        </div>
      </div>

      <section className="product-list-card">
        <div className="product-list-toolbar">
          <div>
            <h2>Product Catalogue</h2>

            <p className="sb-muted">
              Products belonging to your selected business.
            </p>
          </div>

          <div className="product-search-box">
            <Search size={17} />

            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search name, SKU, barcode..."
              aria-label="Search products"
            />
          </div>
        </div>

        {loading ? (
          <div className="product-state">
            <span className="product-loader" />
            <p>Loading products...</p>
          </div>
        ) : filteredProducts.length === 0 ? (
          <div className="product-state">
            <span className="product-empty-icon">
              <Package size={30} />
            </span>

            <h3>
              {search ? 'No matching products' : 'No products yet'}
            </h3>

            <p>
              {search
                ? 'Try another product name, SKU or barcode.'
                : 'Add your first product to get started.'}
            </p>

            {!search && (
              <button
                type="button"
                className="sb-primary-button"
                onClick={openCreateForm}
              >
                <Plus size={16} />
                Add Product
              </button>
            )}
          </div>
        ) : (
          <div className="product-table-wrap">
            <table className="product-table">
              <thead>
                <tr>
                  <th>Product</th>
                  <th>SKU / Barcode</th>
                  <th>Price</th>
                  <th>GST</th>
                  <th>Total stock</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {filteredProducts.map((product, index) => (
                  <tr key={product.id}>
                    <td>
                      <div className="product-name-cell">
                        <span
                          className={`product-row-icon product-color-${index % 6}`}
                        >
                          <Package size={18} />
                        </span>

                        <div>
                          <strong>{product.name}</strong>

                          <small>
                            HSN: {product.hsnCode || '—'}
                          </small>
                        </div>
                      </div>
                    </td>

                    <td>
                      <div className="product-code-cell">
                        <span>{product.sku}</span>

                        <small>
                          <Barcode size={13} />
                          {product.barcode || 'No barcode'}
                        </small>
                      </div>
                    </td>

                    <td className="product-price">
                      {formatCurrency(product.price)}
                    </td>

                    <td>
                      <span className="product-gst-badge">
                        {Number(product.gstRate || 0)}%
                      </span>
                    </td>

                    <td>
                      <span className="product-stock-badge stock-good">
                        {Number(product.quantity) || 0}
                      </span>
                    </td>

                    <td>
                      <span
                        className={`product-active-badge ${
                          product.active
                            ? ''
                            : 'product-inactive-badge'
                        }`}
                      >
                        {product.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>

                    <td>
                      <div className="product-row-actions">
                        <button
                          type="button"
                          className="product-action-edit"
                          onClick={() => openEditForm(product)}
                          aria-label={`Edit ${product.name}`}
                          title="Edit product"
                        >
                          <Pencil size={16} />
                        </button>

                        <button
                          type="button"
                          className="product-action-delete"
                          onClick={() => handleDelete(product)}
                          aria-label={`Delete ${product.name}`}
                          title="Deactivate product"
                        >
                          <Trash2 size={16} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {!loading && filteredProducts.length > 0 && (
          <div className="product-list-footer">
            Showing {filteredProducts.length} of {products.length} products
          </div>
        )}
      </section>

      {formOpen && (
        <ProductForm
          product={selectedProduct}
          branches={branches}
          onSubmit={handleSave}
          onClose={() => {
            if (!saving) {
              setFormOpen(false);
              setSelectedProduct(null);
            }
          }}
          loading={saving}
        />
      )}
    </motion.div>
  );
}
