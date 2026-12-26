
import { useState } from 'react';
import { X, FolderPlus } from 'lucide-react';


function CategoryFormContent({
  category,
  onSubmit,
  onClose,
  loading
}) {
  const [form, setForm] = useState(() => ({
    name: category?.name || '',
    description: category?.description || '',
  }));

  const [errors, setErrors] = useState({});

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({ ...previous, [name]: value }));
    setErrors((previous) => ({ ...previous, [name]: '' }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();

    const nextErrors = {};
    const name = form.name.trim();
    const description = form.description.trim();

    if (!name) nextErrors.name = 'Category name is required';
    if (name.length > 100) nextErrors.name = 'Maximum 100 characters';
    if (description.length > 500) {
      nextErrors.description = 'Maximum 500 characters';
    }

    setErrors(nextErrors);

    if (Object.keys(nextErrors).length > 0 || loading) return;

    onSubmit({
      name,
      description: description || null,
    });
  };

  return (
    <div
      className="category-modal-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !loading) {
          onClose();
        }
      }}
    >
      <section
        className="category-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="category-form-title"
      >
        <div className="category-modal-header">
          <span className="category-modal-icon">
            <FolderPlus size={22} />
          </span>

          <div>
            <h2 id="category-form-title">
              {category ? 'Edit Category' : 'Add Category'}
            </h2>
            <p>
              {category
                ? 'Update category details.'
                : 'Create a new product category.'}
            </p>
          </div>

          <button
            type="button"
            className="category-close-button"
            onClick={onClose}
            disabled={loading}
            aria-label="Close"
          >
            <X size={19} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="category-form-field">
            <label htmlFor="category-name">
              Category name <span>*</span>
            </label>

            <input
              id="category-name"
              name="name"
              value={form.name}
              onChange={handleChange}
              maxLength={100}
              placeholder="Example: Electronics"
              disabled={loading}
              className={errors.name ? 'has-error' : ''}
            />

            {errors.name && <small>{errors.name}</small>}
          </div>

          <div className="category-form-field">
            <label htmlFor="category-description">Description</label>

            <textarea
              id="category-description"
              name="description"
              value={form.description}
              onChange={handleChange}
              maxLength={500}
              rows={4}
              placeholder="Enter category description (optional)"
              disabled={loading}
              className={errors.description ? 'has-error' : ''}
            />

            <div className="category-character-count">
              {form.description.length}/500
            </div>

            {errors.description && (
              <small>{errors.description}</small>
            )}
          </div>

          <div className="category-modal-actions">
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
                : category
                  ? 'Save Changes'
                  : 'Create Category'}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}

export default function CategoryForm(props) {
  return (
    <CategoryFormContent
      key={JSON.stringify(props.category ?? null)}
      {...props}
    />
  );
}
