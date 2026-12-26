
import { useEffect, useState } from "react";
import { Building2, Save, RefreshCw } from "lucide-react";
import businessService from "../services/businessService";
import "../styles/business-settings.css";

const BusinessSettingsPage = () => {
  const [form, setForm] = useState({
    name: "",
    currencyCode: "INR",
    timeZone: "Asia/Kolkata",
  });

  const [active, setActive] = useState(true);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
  let active = true;

  const fetchBusiness = async () => {
    try {
      const data = await businessService.getBusiness();

      if (!active) return;

      setForm({
        name: data.name || '',
        currencyCode: data.currencyCode || 'INR',
        timeZone: data.timeZone || 'Asia/Kolkata'
      });

      setActive(data.active ?? true);
    } catch (err) {
      if (active) {
        setError(
          err.response?.data?.message ||
          'Unable to load business details.'
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchBusiness();

  return () => {
    active = false;
  };
}, []);

  const loadBusiness = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await businessService.getBusiness();

      setForm({
        name: data.name || "",
        currencyCode: data.currencyCode || "INR",
        timeZone: data.timeZone || "Asia/Kolkata",
      });

      setActive(data.active ?? true);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load business details."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;

    setForm((previous) => ({
      ...previous,
      [name]: name === "currencyCode"
        ? value.toUpperCase()
        : value,
    }));

    setSuccess("");
    setError("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError("");
    setSuccess("");

    if (!form.name.trim()) {
      setError("Business name is required.");
      return;
    }

    if (!/^[A-Z]{3}$/.test(form.currencyCode)) {
      setError("Currency code must contain 3 uppercase letters.");
      return;
    }

    if (!form.timeZone.trim()) {
      setError("Time zone is required.");
      return;
    }

    try {
      setSaving(true);

      const updated = await businessService.updateBusiness({
        name: form.name.trim(),
        currencyCode: form.currencyCode,
        timeZone: form.timeZone.trim(),
      });

      setForm({
        name: updated.name || form.name.trim(),
        currencyCode: updated.currencyCode || form.currencyCode,
        timeZone: updated.timeZone || form.timeZone.trim(),
      });

      setActive(updated.active ?? active);
      setSuccess("Business settings updated successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update business settings."
      );
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="business-settings-loading">
        <RefreshCw size={22} className="business-settings-spinner" />
        <p>Loading business settings...</p>
      </div>
    );
  }

  return (
    <div className="business-settings-page">
      <div className="business-settings-header">
        <div>
          <h1>Business Settings</h1>
          <p>Manage your business information and regional preferences.</p>
        </div>
      </div>

      <div className="business-settings-card">
        <div className="business-settings-card-header">
          <div className="business-settings-icon">
            <Building2 size={24} />
          </div>

          <div>
            <h2>Business Information</h2>
            <p>Update your business profile details.</p>
          </div>
        </div>

        {error && (
          <div className="business-settings-error">{error}</div>
        )}

        {success && (
          <div className="business-settings-success">{success}</div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="business-settings-field">
            <label htmlFor="business-name">Business Name</label>
            <input
              id="business-name"
              type="text"
              name="name"
              value={form.name}
              onChange={handleChange}
              maxLength={150}
              placeholder="Enter business name"
              required
            />
          </div>

          <div className="business-settings-grid">
            <div className="business-settings-field">
              <label htmlFor="currency-code">Currency Code</label>
              <input
                id="currency-code"
                type="text"
                name="currencyCode"
                value={form.currencyCode}
                onChange={handleChange}
                maxLength={3}
                placeholder="INR"
                required
              />
              <small>Use a 3-letter uppercase code, such as INR.</small>
            </div>

            <div className="business-settings-field">
              <label htmlFor="time-zone">Time Zone</label>
              <input
                id="time-zone"
                type="text"
                name="timeZone"
                value={form.timeZone}
                onChange={handleChange}
                maxLength={100}
                placeholder="Asia/Kolkata"
                required
              />
              <small>Example: Asia/Kolkata</small>
            </div>
          </div>

          <div className="business-settings-status">
            <span>Business Status</span>
            <strong className={active ? "status-active" : "status-inactive"}>
              {active ? "Active" : "Inactive"}
            </strong>
          </div>

          <div className="business-settings-actions">
            <button
              type="button"
              className="business-settings-cancel"
              onClick={loadBusiness}
              disabled={saving}
            >
              Reset
            </button>

            <button
              type="submit"
              className="business-settings-save"
              disabled={saving}
            >
              <Save size={17} />
              {saving ? "Saving..." : "Save Changes"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default BusinessSettingsPage;
