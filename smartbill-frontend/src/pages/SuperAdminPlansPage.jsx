
import { useEffect, useState } from "react";
import { Plus, RefreshCw, Search, Edit, Power, X } from "lucide-react";
import superAdminPlanService from "../services/superAdminPlanService";
import "../styles/super-admin-plans.css";

const initialForm = {
  name: "",
  code: "",
  description: "",
  price: "",
  durationDays: "",
  maxEmployees: "",
  maxProducts: "",
  billingCycle: ""
};

function SuperAdminPlansPage() {
  const [plans, setPlans] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [editingId, setEditingId] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadPlans = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await superAdminPlanService.getAllPlans();
      setPlans(Array.isArray(data) ? data : data?.content || []);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load subscription plans.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;

    const fetchPlans = async () => {
      try {
        const data = await superAdminPlanService.getAllPlans();

        if (active) {
          setPlans(Array.isArray(data) ? data : data?.content || []);
          setError("");
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              "Unable to load subscription plans."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchPlans();

    return () => {
      active = false;
    };
  }, []);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const openCreateForm = () => {
    setEditingId(null);
    setForm(initialForm);
    setShowForm(true);
    setError("");
    setMessage("");
  };

  const openEditForm = (plan) => {
    setEditingId(plan.id);
    setForm({
      name: plan.name || "",
      code: plan.code || "",
      description: plan.description || "",
      price: plan.price ?? "",
      durationDays: plan.durationDays ?? "",
      maxEmployees: plan.maxEmployees ?? "",
      maxProducts: plan.maxProducts ?? "",
      billingCycle: plan.billingCycle || ""
    });
    setShowForm(true);
    setError("");
    setMessage("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      setSaving(true);
      setError("");
      setMessage("");

      const payload = {
        name: form.name.trim(),
        code: form.code.trim(),
        description: form.description.trim(),
        price: Number(form.price),
        durationDays: Number(form.durationDays),
        maxEmployees: Number(form.maxEmployees),
        maxProducts: Number(form.maxProducts),
        billingCycle: form.billingCycle.trim()
      };

      if (editingId) {
        await superAdminPlanService.updatePlan(editingId, payload);
        setMessage("Subscription plan updated successfully.");
      } else {
        await superAdminPlanService.createPlan(payload);
        setMessage("Subscription plan created successfully.");
      }

      setShowForm(false);
      setForm(initialForm);
      setEditingId(null);
      await loadPlans();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save subscription plan.");
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (plan) => {
    const nextStatus = !plan.active;
    const confirmed = window.confirm(
      `Are you sure you want to ${nextStatus ? "activate" : "deactivate"} this plan?`
    );

    if (!confirmed) return;

    try {
      setError("");
      setMessage("");
      await superAdminPlanService.updatePlanStatus(plan.id, nextStatus);
      setMessage("Plan status updated successfully.");
      await loadPlans();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to update plan status.");
    }
  };

  const filteredPlans = plans.filter((plan) =>
    [plan.name, plan.code, plan.billingCycle]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(search.toLowerCase()))
  );

  return (
    <div className="super-plans-page">
      <div className="super-plans-header">
        <div>
          <span className="super-plans-eyebrow">PLATFORM MANAGEMENT</span>
          <h2>Subscription Plans</h2>
          <p>Create, update and manage business subscription plans.</p>
        </div>
        <button className="super-plan-primary-btn" onClick={openCreateForm}>
          <Plus size={18} /> Create Plan
        </button>
      </div>

      {error && <div className="super-plan-alert error">{error}</div>}
      {message && <div className="super-plan-alert success">{message}</div>}

      <div className="super-plans-toolbar">
        <div className="super-plan-search">
          <Search size={18} />
          <input
            type="text"
            placeholder="Search plans by name, code or billing cycle..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <button className="super-plan-secondary-btn" onClick={loadPlans}>
          <RefreshCw size={16} /> Refresh
        </button>
      </div>

      {showForm && (
        <div className="super-plan-form-card">
          <div className="super-plan-form-header">
            <h3>{editingId ? "Update Subscription Plan" : "Create Subscription Plan"}</h3>
            <button type="button" className="super-plan-close-btn" onClick={() => setShowForm(false)}>
              <X size={20} />
            </button>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="super-plan-form-grid">
              <div className="super-plan-field">
                <label>Plan Name *</label>
                <input name="name" value={form.name} onChange={handleChange} required maxLength={100} />
              </div>
              <div className="super-plan-field">
                <label>Plan Code *</label>
                <input name="code" value={form.code} onChange={handleChange} required maxLength={50} />
              </div>
              <div className="super-plan-field">
                <label>Price *</label>
                <input name="price" type="number" min="0" step="0.01" value={form.price} onChange={handleChange} required />
              </div>
              <div className="super-plan-field">
                <label>Duration (Days) *</label>
                <input name="durationDays" type="number" min="1" value={form.durationDays} onChange={handleChange} required />
              </div>
              <div className="super-plan-field">
                <label>Maximum Employees *</label>
                <input name="maxEmployees" type="number" min="1" value={form.maxEmployees} onChange={handleChange} required />
              </div>
              <div className="super-plan-field">
                <label>Maximum Products *</label>
                <input name="maxProducts" type="number" min="1" value={form.maxProducts} onChange={handleChange} required />
              </div>
              <div className="super-plan-field">
                <label>Billing Cycle *</label>
                <input name="billingCycle" value={form.billingCycle} onChange={handleChange} placeholder="Enter backend-supported value" required maxLength={30} />
              </div>
              <div className="super-plan-field full-width">
                <label>Description</label>
                <textarea name="description" value={form.description} onChange={handleChange} rows="3" maxLength={500} />
              </div>
            </div>
            <div className="super-plan-form-actions">
              <button type="button" className="super-plan-secondary-btn" onClick={() => setShowForm(false)}>Cancel</button>
              <button type="submit" className="super-plan-primary-btn" disabled={saving}>
                {saving ? "Saving..." : editingId ? "Update Plan" : "Create Plan"}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="super-plans-table-card">
        <div className="super-plans-table-header">
          <h3>All Subscription Plans</h3>
          <span>{filteredPlans.length} plans</span>
        </div>

        {loading ? (
          <div className="super-plan-empty">Loading subscription plans...</div>
        ) : filteredPlans.length === 0 ? (
          <div className="super-plan-empty">No subscription plans found.</div>
        ) : (
          <div className="super-plans-table-wrapper">
            <table className="super-plans-table">
              <thead>
                <tr>
                  <th>Plan</th>
                  <th>Price</th>
                  <th>Duration</th>
                  <th>Employees</th>
                  <th>Products</th>
                  <th>Billing Cycle</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredPlans.map((plan) => (
                  <tr key={plan.id}>
                    <td>
                      <strong>{plan.name}</strong>
                      <small>{plan.code}</small>
                    </td>
                    <td>₹{Number(plan.price || 0).toLocaleString("en-IN")}</td>
                    <td>{plan.durationDays} days</td>
                    <td>{plan.maxEmployees}</td>
                    <td>{plan.maxProducts}</td>
                    <td>{plan.billingCycle}</td>
                    <td>
                      <span className={`super-plan-status ${plan.active ? "active" : "inactive"}`}>
                        {plan.active ? "Active" : "Inactive"}
                      </span>
                    </td>
                    <td>
                      <div className="super-plan-actions">
                        <button title="Edit plan" onClick={() => openEditForm(plan)}>
                          <Edit size={16} />
                        </button>
                        <button title={plan.active ? "Deactivate plan" : "Activate plan"} onClick={() => handleStatusChange(plan)}>
                          <Power size={16} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default SuperAdminPlansPage;
