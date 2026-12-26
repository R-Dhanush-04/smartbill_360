import { useEffect, useState } from 'react';
import {
  Plus,
  Search,
  Pencil,
  Trash2,
  RefreshCw,
  Store,
  X,
  MapPin,
  Phone
} from 'lucide-react';

import branchService from '../services/branchService';
import '../styles/branches.css';

const emptyForm = {
  name: '',
  branchCode: '',
  phone: '',
  address: ''
};

function BranchPage() {
  const [branches, setBranches] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const role = localStorage.getItem('role');
  const isOwner = role === 'OWNER';

  const loadBranches = async () => {
    try {
      setLoading(true);
      setError('');

      const data = await branchService.getAll();
      setBranches(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to load branches.'
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;

    const fetchBranches = async () => {
      try {
        const data = await branchService.getAll();

        if (active) {
          setBranches(Array.isArray(data) ? data : []);
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
            'Unable to load branches.'
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchBranches();

    return () => {
      active = false;
    };
  }, []);

  const filteredBranches = branches.filter((branch) => {
    const term = search.trim().toLowerCase();

    return (
      branch.name?.toLowerCase().includes(term) ||
      branch.branchCode?.toLowerCase().includes(term) ||
      branch.phone?.toLowerCase().includes(term) ||
      branch.address?.toLowerCase().includes(term)
    );
  });

  const openCreateForm = () => {
    setEditingId(null);
    setForm(emptyForm);
    setError('');
    setShowForm(true);
  };

  const openEditForm = async (id) => {
    try {
      setError('');

      const branch = await branchService.getById(id);

      setEditingId(id);
      setForm({
        name: branch.name || '',
        branchCode: branch.branchCode || '',
        phone: branch.phone || '',
        address: branch.address || ''
      });

      setShowForm(true);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to load branch details.'
      );
    }
  };

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: name === 'branchCode'
        ? value.toUpperCase()
        : value
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (!form.name.trim() || !form.branchCode.trim()) {
      setError('Branch name and branch code are required.');
      return;
    }

    const payload = {
      name: form.name.trim(),
      branchCode: form.branchCode.trim().toUpperCase(),
      phone: form.phone.trim() || null,
      address: form.address.trim() || null
    };

    try {
      setSaving(true);
      setError('');

      if (editingId) {
        await branchService.update(editingId, payload);
      } else {
        await branchService.create(payload);
      }

      setShowForm(false);
      setForm(emptyForm);
      setEditingId(null);

      await loadBranches();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to save branch. Please check the entered details.'
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async (branch) => {
    const confirmed = window.confirm(
      `Deactivate branch "${branch.name}"?`
    );

    if (!confirmed) return;

    try {
      setError('');
      await branchService.deactivate(branch.id);
      await loadBranches();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to deactivate branch.'
      );
    }
  };

  const closeForm = () => {
    setShowForm(false);
    setEditingId(null);
    setForm(emptyForm);
    setError('');
  };

  return (
    <div className="branch-page">
      <div className="branch-header">
        <div>
          <h1>Branch Management</h1>
          <p>Manage your business branches and locations.</p>
        </div>

        <div className="branch-header-actions">
          <button
            className="branch-refresh-btn"
            onClick={loadBranches}
            disabled={loading}
          >
            <RefreshCw size={16} />
            Refresh
          </button>

          {isOwner && (
            <button
              className="branch-add-btn"
              onClick={openCreateForm}
            >
              <Plus size={18} />
              Add Branch
            </button>
          )}
        </div>
      </div>

      {error && (
        <div className="branch-error">
          {error}
        </div>
      )}

      <div className="branch-stats">
        <div className="branch-stat-card">
          <div className="branch-stat-icon">
            <Store size={22} />
          </div>
          <div>
            <span>Total Active Branches</span>
            <h2>{branches.length}</h2>
          </div>
        </div>
      </div>

      <div className="branch-toolbar">
        <div className="branch-search">
          <Search size={18} />
          <input
            type="text"
            placeholder="Search by branch name, code, phone..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>
      </div>

      {loading ? (
        <div className="branch-state">
          Loading branches...
        </div>
      ) : filteredBranches.length === 0 ? (
        <div className="branch-empty">
          <Store size={34} />
          <h3>No branches found</h3>
          <p>
            {search
              ? 'Try another search term.'
              : 'Add your first branch to get started.'}
          </p>
        </div>
      ) : (
        <div className="branch-grid">
          {filteredBranches.map((branch) => (
            <article className="branch-card" key={branch.id}>
              <div className="branch-card-top">
                <div className="branch-card-icon">
                  <Store size={22} />
                </div>

                <span className="branch-status">
                  {branch.active === false ? 'Inactive' : 'Active'}
                </span>
              </div>

              <h3>{branch.name}</h3>

              <div className="branch-code">
                Code: {branch.branchCode || '-'}
              </div>

              <div className="branch-info">
                <div>
                  <Phone size={15} />
                  <span>{branch.phone || 'No phone number'}</span>
                </div>

                <div>
                  <MapPin size={15} />
                  <span>{branch.address || 'No address provided'}</span>
                </div>
              </div>

              {isOwner && (
                <div className="branch-card-actions">
                  <button
                    className="branch-edit-btn"
                    onClick={() => openEditForm(branch.id)}
                  >
                    <Pencil size={15} />
                    Edit
                  </button>

                  <button
                    className="branch-delete-btn"
                    onClick={() => handleDeactivate(branch)}
                  >
                    <Trash2 size={15} />
                    Deactivate
                  </button>
                </div>
              )}
            </article>
          ))}
        </div>
      )}

      {showForm && (
        <div className="branch-modal-overlay">
          <div className="branch-modal">
            <div className="branch-modal-header">
              <div>
                <h2>{editingId ? 'Edit Branch' : 'Add Branch'}</h2>
                <p>Enter the branch information below.</p>
              </div>

              <button
                className="branch-close-btn"
                onClick={closeForm}
                type="button"
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="branch-form-group">
                <label>Branch Name *</label>
                <input
                  name="name"
                  value={form.name}
                  onChange={handleChange}
                  maxLength={150}
                  placeholder="Enter branch name"
                  required
                />
              </div>

              <div className="branch-form-group">
                <label>Branch Code *</label>
                <input
                  name="branchCode"
                  value={form.branchCode}
                  onChange={handleChange}
                  maxLength={30}
                  placeholder="Example: SALEM-01"
                  required
                />
              </div>

              <div className="branch-form-group">
                <label>Phone Number</label>
                <input
                  name="phone"
                  value={form.phone}
                  onChange={handleChange}
                  maxLength={20}
                  placeholder="Enter phone number"
                />
              </div>

              <div className="branch-form-group">
                <label>Address</label>
                <textarea
                  name="address"
                  value={form.address}
                  onChange={handleChange}
                  maxLength={255}
                  rows={3}
                  placeholder="Enter branch address"
                />
              </div>

              <div className="branch-form-actions">
                <button
                  type="button"
                  className="branch-cancel-btn"
                  onClick={closeForm}
                  disabled={saving}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="branch-save-btn"
                  disabled={saving}
                >
                  {saving
                    ? 'Saving...'
                    : editingId
                      ? 'Update Branch'
                      : 'Create Branch'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default BranchPage;