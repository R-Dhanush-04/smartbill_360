
import { useEffect, useMemo, useState,useCallback } from 'react';
import { motion } from 'framer-motion';
import { Folder, Plus, Search, Pencil, Trash2, RefreshCw, AlertCircle, CalendarDays } from 'lucide-react';

import CategoryForm from '../components/categories/CategoryForm';
import { getCategories, createCategory, updateCategory, deleteCategory } from '../services/categoryService';

import '../styles/categories.css';

const getErrorMessage = (error) => error?.response?.data?.message || error?.response?.data?.error || error?.message || 'Something went wrong. Please try again.';

const formatDate = (value) => {
  if (!value) return '—';

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';

  return new Intl.DateTimeFormat('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }).format(date);
};

export default function CategoryPage() {
  const [categories, setCategories] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [formOpen, setFormOpen] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadCategories = useCallback(async () => {
  setLoading(true);
  setError('');

  try {
    const data = await getCategories();
    setCategories(Array.isArray(data) ? data : []);
  } catch (err) {
    setError(getErrorMessage(err));
  } finally {
    setLoading(false);
  }
}, []);

useEffect(() => {
  let active = true;

  const fetchCategories = async () => {
    try {
      const data = await getCategories();

      if (active) {
        setCategories(Array.isArray(data) ? data : []);
        setError('');
      }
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

  fetchCategories();

  return () => {
    active = false;
  };
}, []);


  const filteredCategories = useMemo(() => {
    const query = search.trim().toLowerCase();

    if (!query) return categories;

    return categories.filter((category) =>
      [category.name, category.description].some((value) =>
        String(value || '').toLowerCase().includes(query)
      )
    );
  }, [categories, search]);

  const activeCount = categories.filter((category) => category.active === true).length;
  const inactiveCount = categories.filter((category) => category.active === false).length;

  const openCreateForm = () => {
    setSelectedCategory(null);
    setError('');
    setSuccess('');
    setFormOpen(true);
  };

  const openEditForm = (category) => {
    setSelectedCategory(category);
    setError('');
    setSuccess('');
    setFormOpen(true);
  };

  const handleSave = async (payload) => {
    setSaving(true);
    setError('');
    setSuccess('');

    try {
      if (selectedCategory) {
        await updateCategory(selectedCategory.id, payload);
        setSuccess('Category updated successfully.');
      } else {
        await createCategory(payload);
        setSuccess('Category created successfully.');
      }

      setFormOpen(false);
      setSelectedCategory(null);
      await loadCategories();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (category) => {
    const confirmed = window.confirm(`Are you sure you want to delete "${category.name}"?`);
    if (!confirmed || deletingId !== null) return;

    setDeletingId(category.id);
    setError('');
    setSuccess('');

    try {
      await deleteCategory(category.id);
      setSuccess('Category deleted successfully.');
      await loadCategories();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <motion.div className="category-page" initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.25 }}>
      <div className="category-page-header">
        <div>
          <span className="category-eyebrow">PRODUCT ORGANIZATION</span>
          <h1 className="sb-page-title">Categories</h1>
          <p className="sb-muted">Organize and manage your business product categories.</p>
        </div>

        <div className="category-header-actions">
          <button type="button" className="sb-secondary-button" onClick={loadCategories} disabled={loading}>
            <RefreshCw size={16} className={loading ? 'category-spin' : ''} /> Refresh
          </button>
          <button type="button" className="sb-primary-button" onClick={openCreateForm}>
            <Plus size={17} /> Add Category
          </button>
        </div>
      </div>

      {error && (
        <div className="category-alert category-alert-error" role="alert">
          <AlertCircle size={18} /><span>{error}</span>
          <button type="button" onClick={() => setError('')} aria-label="Dismiss error">×</button>
        </div>
      )}

      {success && (
        <div className="category-alert category-alert-success" role="status">
          <span>{success}</span>
          <button type="button" onClick={() => setSuccess('')} aria-label="Dismiss message">×</button>
        </div>
      )}

      <div className="category-stats-grid">
        <div className="category-stat-card category-stat-lavender">
          <span className="category-stat-icon"><Folder size={21} /></span>
          <div><p>Total categories</p><strong>{loading ? '—' : categories.length}</strong></div>
        </div>

        <div className="category-stat-card category-stat-mint">
          <span className="category-stat-icon"><Folder size={21} /></span>
          <div><p>Active categories</p><strong>{loading ? '—' : activeCount}</strong></div>
        </div>

        <div className="category-stat-card category-stat-peach">
          <span className="category-stat-icon"><Folder size={21} /></span>
          <div><p>Inactive categories</p><strong>{loading ? '—' : inactiveCount}</strong></div>
        </div>
      </div>

      <section className="category-list-card">
        <div className="category-list-toolbar">
          <div>
            <h2>Category List</h2>
            <p className="sb-muted">Manage category names and descriptions.</p>
          </div>

          <div className="category-search-box">
            <Search size={17} />
            <input type="search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search categories..." aria-label="Search categories" />
          </div>
        </div>

        {loading ? (
          <div className="category-state"><span className="category-loader" /><p>Loading categories...</p></div>
        ) : filteredCategories.length === 0 ? (
          <div className="category-state">
            <span className="category-empty-icon"><Folder size={30} /></span>
            <h3>{search ? 'No matching categories' : 'No categories yet'}</h3>
            <p>{search ? 'Try another category name or description.' : 'Create your first category to organize products.'}</p>
            {!search && <button type="button" className="sb-primary-button" onClick={openCreateForm}><Plus size={16} /> Add Category</button>}
          </div>
        ) : (
          <div className="category-table-wrap">
            <table className="category-table">
              <thead>
                <tr><th>Category</th><th>Description</th><th>Created date</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {filteredCategories.map((category, index) => (
                  <tr key={category.id}>
                    <td>
                      <div className="category-name-cell">
                        <span className={`category-row-icon category-color-${index % 5}`}><Folder size={18} /></span>
                        <strong>{category.name}</strong>
                      </div>
                    </td>
                    <td><span className="category-description">{category.description || '—'}</span></td>
                    <td><span className="category-date"><CalendarDays size={14} /> {formatDate(category.createdAt)}</span></td>
                    <td><span className={`category-status ${category.active ? 'category-status-active' : 'category-status-inactive'}`}>{category.active ? 'Active' : 'Inactive'}</span></td>
                    <td>
                      <div className="category-row-actions">
                        <button type="button" className="category-edit-button" onClick={() => openEditForm(category)} aria-label={`Edit ${category.name}`} title="Edit category"><Pencil size={16} /></button>
                        <button type="button" className="category-delete-button" onClick={() => handleDelete(category)} disabled={deletingId !== null} aria-label={`Delete ${category.name}`} title="Delete category">{deletingId === category.id ? '...' : <Trash2 size={16} />}</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {!loading && filteredCategories.length > 0 && <div className="category-list-footer">Showing {filteredCategories.length} of {categories.length} categories</div>}
      </section>

      {formOpen && (
        <CategoryForm
          category={selectedCategory}
          onSubmit={handleSave}
          onClose={() => {
            if (!saving) {
              setFormOpen(false);
              setSelectedCategory(null);
            }
          }}
          loading={saving}
        />
      )}
    </motion.div>
  );
}
