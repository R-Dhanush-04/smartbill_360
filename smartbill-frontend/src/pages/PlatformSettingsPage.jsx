
import { useCallback, useEffect, useState } from "react";
import {
  RefreshCw,
  Save,
  Mail,
  Phone,
  Building2,
  AlertCircle,
  CheckCircle,
  Clock,
  Wrench
} from "lucide-react";

import superAdminService from "../services/superAdminService";
import "../styles/platform-settings.css";

const initialSettings = {
  platformName: "",
  supportEmail: "",
  supportPhone: "",
  maintenanceMode: false,
  maintenanceMessage: "",
};

function formatDate(value) {
  if (!value) return "-";

  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? "-"
    : date.toLocaleString("en-IN", {
        dateStyle: "medium",
        timeStyle: "short",
      });
}

function PlatformSettingsPage() {
  const [settings, setSettings] = useState(initialSettings);
  const [updatedAt, setUpdatedAt] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadSettings = useCallback(async () => {
    setLoading(true);
    setError("");
    setSuccess("");

    try {
      const data = await superAdminService.getPlatformSettings();

      setSettings({
        platformName: data?.platformName ?? "",
        supportEmail: data?.supportEmail ?? "",
        supportPhone: data?.supportPhone ?? "",
        maintenanceMode: data?.maintenanceMode ?? false,
        maintenanceMessage: data?.maintenanceMessage ?? "",
      });

      setUpdatedAt(data?.updatedAt ?? null);
    } catch (err) {
      setError(
        err?.response?.data?.message ||
        err?.response?.data?.detail ||
        "Unable to load platform settings."
      );
    } finally {
      setLoading(false);
    }
  }, []);

 useEffect(() => {
  let active = true;

  const fetchSettings = async () => {
    setLoading(true);
    setError("");

    try {
      const data = await superAdminService.getPlatformSettings();

      if (!active) return;

      setSettings({
        platformName: data?.platformName ?? "",
        supportEmail: data?.supportEmail ?? "",
        supportPhone: data?.supportPhone ?? "",
        maintenanceMode: data?.maintenanceMode ?? false,
        maintenanceMessage: data?.maintenanceMessage ?? "",
      });

      setUpdatedAt(data?.updatedAt ?? null);
    } catch (err) {
      if (active) {
        setError(
          err?.response?.data?.message ||
          err?.response?.data?.detail ||
          "Unable to load platform settings."
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchSettings();

  return () => {
    active = false;
  };
}, []);

  function handleChange(event) {
    const { name, value, checked, type } = event.target;

    setSettings((previous) => ({
      ...previous,
      [name]: type === "checkbox" ? checked : value,
    }));

    setError("");
    setSuccess("");
  }

  async function handleSubmit(event) {
    event.preventDefault();

    setError("");
    setSuccess("");

    if (!settings.platformName.trim()) {
      setError("Platform name is required.");
      return;
    }

    if (settings.maintenanceMode && !settings.maintenanceMessage.trim()) {
      setError("Maintenance message is required when maintenance mode is enabled.");
      return;
    }

    setSaving(true);

    try {
      const payload = {
        platformName: settings.platformName.trim(),
        supportEmail: settings.supportEmail.trim() || null,
        supportPhone: settings.supportPhone.trim() || null,
        maintenanceMode: settings.maintenanceMode,
        maintenanceMessage: settings.maintenanceMessage.trim() || null,
      };

      const data = await superAdminService.updatePlatformSettings(payload);
      const saved = data && typeof data === "object" ? data : payload;

      setSettings({
        platformName: saved.platformName ?? payload.platformName,
        supportEmail: saved.supportEmail ?? payload.supportEmail ?? "",
        supportPhone: saved.supportPhone ?? payload.supportPhone ?? "",
        maintenanceMode: saved.maintenanceMode ?? payload.maintenanceMode,
        maintenanceMessage: saved.maintenanceMessage ?? payload.maintenanceMessage ?? "",
      });

      setUpdatedAt(saved.updatedAt ?? updatedAt);
      setSuccess("Platform settings updated successfully.");
    } catch (err) {
      setError(
        err?.response?.data?.message ||
        err?.response?.data?.detail ||
        "Unable to update platform settings."
      );
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return (
      <div className="ps-loading">
        <RefreshCw className="ps-spin" size={22} />
        Loading platform settings...
      </div>
    );
  }

  return (
    <main className="ps-page">
      <header className="ps-header">
        <div>
          <span className="ps-eyebrow">SUPER ADMIN / CONFIGURATION</span>
          <h1 className="sb-page-title">Platform Settings</h1>
          <p className="sb-muted">Manage platform identity, support contact and maintenance mode.</p>
        </div>
        <button type="button" className="sb-secondary-button" onClick={loadSettings} disabled={saving}>
          <RefreshCw size={16} />
          Refresh
        </button>
      </header>

      {error && (
        <div className="ps-alert ps-alert-error" role="alert">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {success && (
        <div className="ps-alert ps-alert-success" role="status">
          <CheckCircle size={18} />
          {success}
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <section className="ps-card sb-card">
          <div className="ps-card-heading">
            <div className="ps-icon ps-icon-lavender">
              <Building2 size={21} />
            </div>
            <div>
              <h2>General Information</h2>
              <p>Configure your platform identity and contact details.</p>
            </div>
          </div>

          <div className="ps-form-grid">
            <div className="ps-field">
              <label htmlFor="platformName">Platform Name *</label>
              <input id="platformName" name="platformName" className="form-control" value={settings.platformName} onChange={handleChange} maxLength={100} required placeholder="Enter platform name" />
            </div>

            <div className="ps-field">
              <label htmlFor="supportEmail">Support Email</label>
              <div className="ps-input-icon">
                <Mail size={17} />
                <input id="supportEmail" name="supportEmail" type="email" className="form-control" value={settings.supportEmail} onChange={handleChange} maxLength={150} placeholder="support@example.com" />
              </div>
            </div>

            <div className="ps-field">
              <label htmlFor="supportPhone">Support Phone</label>
              <div className="ps-input-icon">
                <Phone size={17} />
                <input id="supportPhone" name="supportPhone" type="tel" className="form-control" value={settings.supportPhone} onChange={handleChange} maxLength={16} pattern="^[+]?[0-9]{10,15}$" title="Enter 10 to 15 digits, optionally starting with +" placeholder="+919876543210" />
              </div>
            </div>
          </div>
        </section>

        <section className="ps-card ps-maintenance-card">
          <div className="ps-card-heading">
            <div className="ps-icon ps-icon-peach">
              <Wrench size={21} />
            </div>
            <div>
              <h2>Maintenance Mode</h2>
              <p>Control platform maintenance availability.</p>
            </div>
          </div>

          <label className="ps-toggle-row">
            <span>
              <strong>Enable Maintenance Mode</strong>
              <small>Enable this when the platform needs maintenance.</small>
            </span>
            <input type="checkbox" name="maintenanceMode" checked={settings.maintenanceMode} onChange={handleChange} />
            <span className="ps-toggle-slider" />
          </label>

          <div className="ps-maintenance-status">
            <span className={`ps-status-dot ${settings.maintenanceMode ? "active" : ""}`} />
            <strong>{settings.maintenanceMode ? "Maintenance mode enabled" : "Platform operating normally"}</strong>
          </div>

          <div className="ps-field">
            <label htmlFor="maintenanceMessage">Maintenance Message{settings.maintenanceMode ? " *" : ""}</label>
            <textarea id="maintenanceMessage" name="maintenanceMessage" className="form-control" value={settings.maintenanceMessage} onChange={handleChange} maxLength={500} rows={4} required={settings.maintenanceMode} placeholder="Enter the message users will see during maintenance" />
            <small className="ps-character-count">{settings.maintenanceMessage.length}/500 characters</small>
          </div>
        </section>

        <section className="ps-footer-card sb-card">
          <div className="ps-updated-info">
            <Clock size={17} />
            <span>Last updated: {formatDate(updatedAt)}</span>
          </div>
          <button type="submit" className="sb-primary-button" disabled={saving}>
            {saving ? (
              <>
                <RefreshCw className="ps-spin" size={16} />
                Saving...
              </>
            ) : (
              <>
                <Save size={16} />
                Save Changes
              </>
            )}
          </button>
        </section>
      </form>
    </main>
  );
}

export default PlatformSettingsPage;
