
import { useState } from 'react';
import { X, PackagePlus } from 'lucide-react';

const initialForm = {
  name: '',
  branchId: '',
  sku: '',
  barcode: '',
  price: '',
  quantity: '0',
  hsnCode: '',
  gstRate: '0',
};

export default function ProductForm(props) {
  return (
    <ProductFormContent
      key={JSON.stringify(props.product ?? null)}
      {...props}
    />
  );
}

function ProductFormContent({
  product,
  branches = [],
  onSubmit,
  onClose,
  loading,
}) {
  const isEdit = Boolean(product);

  const [form, setForm] = useState(() =>
    product
      ? {
          name: product.name || '',
          branchId: '',
          sku: product.sku || '',
          barcode: product.barcode || '',
          price: product.price ?? '',
          quantity: '0',
          hsnCode: product.hsnCode || '',
          gstRate: product.gstRate ?? '0',
        }
      : { ...initialForm }
  );

  const [errors, setErrors] = useState({});

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));

    setErrors((previous) => ({
      ...previous,
      [name]: '',
    }));
  };

  const validate = () => {
    const nextErrors = {};

    if (!form.name.trim()) {
      nextErrors.name = 'Product name is required';
    }

    if (form.name.trim().length > 150) {
      nextErrors.name = 'Maximum 150 characters';
    }

    if (!form.sku.trim()) {
      nextErrors.sku = 'SKU is required';
    }

    if (form.sku.trim().length > 50) {
      nextErrors.sku = 'Maximum 50 characters';
    }

    if (form.barcode.trim().length > 100) {
      nextErrors.barcode = 'Maximum 100 characters';
    }

    if (form.hsnCode.trim().length > 20) {
      nextErrors.hsnCode = 'Maximum 20 characters';
    }

    const price = Number(form.price);

    if (
      form.price === '' ||
      !Number.isFinite(price) ||
      price <= 0
    ) {
      nextErrors.price = 'Enter a price greater than zero';
    } else if (!/^\d{1,8}(\.\d{1,2})?$/.test(form.price)) {
      nextErrors.price = 'Maximum 8 digits and 2 decimal places';
    }

    const gst = Number(form.gstRate);

    if (
      form.gstRate === '' ||
      !Number.isFinite(gst) ||
      gst < 0 ||
      gst > 100
    ) {
      nextErrors.gstRate = 'GST must be between 0 and 100';
    } else if (!/^\d{1,3}(\.\d{1,2})?$/.test(form.gstRate)) {
      nextErrors.gstRate = 'Maximum 2 decimal places';
    }

    if (!isEdit && !form.branchId) {
      nextErrors.branchId = 'Select a branch';
    }

    if (!isEdit) {
      const quantity = Number(form.quantity);

      if (
        form.quantity === '' ||
        !Number.isInteger(quantity) ||
        quantity < 0
      ) {
        nextErrors.quantity = 'Enter a valid non-negative quantity';
      }
    }

    setErrors(nextErrors);

    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = (event) => {
    event.preventDefault();

    if (loading || !validate()) {
      return;
    }

    const payload = {
      name: form.name.trim(),
      sku: form.sku.trim(),
      barcode: form.barcode.trim() || null,
      price: Number(form.price).toFixed(2),
      hsnCode: form.hsnCode.trim() || null,
      gstRate: Number(form.gstRate).toFixed(2),
    };

    if (!isEdit) {
      payload.branchId = Number(form.branchId);
      payload.quantity = Number(form.quantity);
    }

    onSubmit(payload);
  };

  const renderField = (
    name,
    label,
    type = 'text',
    options = {}
  ) => (
    <div className="product-form-field">
      <label htmlFor={`product-${name}`}>
        {label}
        {options.required && <span> *</span>}
      </label>

      {options.select ? (
        <select
          id={`product-${name}`}
          name={name}
          value={form[name]}
          onChange={handleChange}
          disabled={loading}
          className={errors[name] ? 'has-error' : ''}
        >
          <option value="">Select branch</option>

          {branches.map((branch) => (
            <option key={branch.id} value={branch.id}>
              {branch.name}
              {branch.code ? ` (${branch.branchCode})` : ''}
            </option>
          ))}
        </select>
      ) : (
        <input
          id={`product-${name}`}
          name={name}
          type={type}
          value={form[name]}
          onChange={handleChange}
          disabled={loading}
          maxLength={options.maxLength}
          min={options.min}
          max={options.max}
          step={options.step}
          placeholder={options.placeholder || ''}
          className={errors[name] ? 'has-error' : ''}
        />
      )}

      {errors[name] && (
        <small className="product-field-error">
          {errors[name]}
        </small>
      )}
    </div>
  );

  return (
    <div
      className="product-modal-backdrop"
      onMouseDown={(event) => {
        if (
          event.target === event.currentTarget &&
          !loading
        ) {
          onClose();
        }
      }}
    >
      <section
        className="product-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="product-form-title"
      >
        <div className="product-modal-header">
          <div className="product-modal-title-icon">
            <PackagePlus size={22} />
          </div>

          <div>
            <h2 id="product-form-title">
              {isEdit ? 'Edit Product' : 'Add New Product'}
            </h2>

            <p>
              {isEdit
                ? 'Update product details.'
                : 'Add a product to your business inventory.'}
            </p>
          </div>

          <button
            type="button"
            className="product-icon-button"
            onClick={onClose}
            disabled={loading}
            aria-label="Close"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="product-form-grid">
            {renderField('name', 'Product name', 'text', {
              required: true,
              maxLength: 150,
              placeholder: 'Enter product name',
            })}

            {renderField('sku', 'SKU', 'text', {
              required: true,
              maxLength: 50,
              placeholder: 'Enter unique SKU',
            })}

            {renderField('barcode', 'Barcode', 'text', {
              maxLength: 100,
              placeholder: 'Scan or enter barcode',
            })}

            {renderField('price', 'Selling price (₹)', 'number', {
              required: true,
              min: '0.01',
              step: '0.01',
              placeholder: '0.00',
            })}

            {renderField('hsnCode', 'HSN code', 'text', {
              maxLength: 20,
              placeholder: 'Optional HSN code',
            })}

            {renderField('gstRate', 'GST rate (%)', 'number', {
              required: true,
              min: '0',
              max: '100',
              step: '0.01',
              placeholder: '0',
            })}

            {!isEdit && (
              <>
                {renderField('branchId', 'Branch', 'text', {
                  required: true,
                  select: true,
                })}

                {renderField(
                  'quantity',
                  'Opening stock quantity',
                  'number',
                  {
                    required: true,
                    min: '0',
                    step: '1',
                    placeholder: '0',
                  }
                )}
              </>
            )}
          </div>

          {isEdit && (
            <div className="product-form-note">
              Stock is managed separately in Inventory.
              Editing product details will not change stock.
            </div>
          )}

          <div className="product-modal-actions">
            <button
              type="button"
              className="sb-secondary-button"
              onClick={onClose}
              disabled={loading}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="sb-primary-button"
              disabled={loading}
            >
              {loading
                ? 'Saving...'
                : isEdit
                  ? 'Save Changes'
                  : 'Create Product'}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
