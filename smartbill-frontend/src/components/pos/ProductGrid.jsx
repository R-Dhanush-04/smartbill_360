
import { Package, Plus } from 'lucide-react';

export default function ProductGrid({ products, onAdd, loading }) {
  const safeProducts = Array.isArray(products) ? products : [];

  if (loading) {
    return <div className="pos-empty">Loading products...</div>;
  }

  if (!safeProducts.length) {
    return (
      <div className="pos-empty">
        <Package size={36} />
        <h3>No products found</h3>
        <p>Try another barcode, product name or SKU.</p>
      </div>
    );
  }

  return (
    <div className="pos-product-grid">
      {safeProducts.map((product, index) => {
        const outOfStock = product.availableQuantity <= 0;

        return (
          <article className={`pos-product-card pos-product-color-${index % 6}`} key={product.productId}>
            <div className="pos-product-top">
              <span className="pos-product-icon">
                <Package size={23} />
              </span>

              <span className={`pos-stock ${outOfStock ? 'out-of-stock' : ''}`}>
                {outOfStock ? 'Out of stock' : `${product.availableQuantity} available`}
              </span>
            </div>

            <h3>{product.productName}</h3>
            <p className="pos-product-sku">SKU: {product.sku || 'N/A'}</p>

            {product.barcode && (
              <p className="pos-product-sku">Barcode: {product.barcode}</p>
            )}

            <div className="pos-product-bottom">
              <strong>₹{Number(product.price || 0).toFixed(2)}</strong>

              <button type="button" disabled={outOfStock} onClick={() => onAdd(product)} aria-label={`Add ${product.productName}`}>
                <Plus size={18} />
              </button>
            </div>
          </article>
        );
      })}
    </div>
  );
}
