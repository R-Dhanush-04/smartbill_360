
import { useState } from "react";

const today = new Date().toISOString().split("T")[0];

const emptyForm = {
  name: "",
  email: "",
  phone: "",
  role: "",
  salary: "0",
  joiningDate: ""
};

function getInitialForm(employee) {
  if (!employee) return emptyForm;

  return {
    name: employee.name || "",
    email: employee.email || "",
    phone: employee.phone || "",
    role: employee.role || "",
    salary: employee.salary ?? "0",
    joiningDate: employee.joiningDate || ""
  };
}

function EmployeeForm({ employee, onSubmit, onCancel, loading }) {
  const [form, setForm] = useState(() => getInitialForm(employee));
  const [error, setError] = useState("");

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    setError("");

    if (!form.name.trim() || !form.email.trim() || !form.role.trim()) {
      setError("Name, email and role are required.");
      return;
    }

    if (form.name.trim().length > 150 ||
        form.email.trim().length > 150 ||
        form.role.trim().length > 50) {
      setError("Please check the maximum field lengths.");
      return;
    }

    if (form.phone.length > 20) {
      setError("Phone number cannot exceed 20 characters.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      setError("Enter a valid email address.");
      return;
    }

    const salary = Number(form.salary);

    if (!Number.isFinite(salary) || salary < 0 || salary > 9999999999.99) {
      setError("Enter a valid salary.");
      return;
    }

    if (form.joiningDate && form.joiningDate > today) {
      setError("Joining date cannot be in the future.");
      return;
    }

    onSubmit({
      name: form.name.trim(),
      email: form.email.trim(),
      phone: form.phone.trim() || null,
      role: form.role.trim(),
      salary: salary,
      joiningDate: form.joiningDate || null
    });
  };

  return (
    <form className="employee-form" onSubmit={handleSubmit}>
      {error && <div className="employee-alert">{error}</div>}

      <div className="employee-form-grid">
        <div className="employee-field">
          <label>Employee Name *</label>
          <input
            name="name"
            value={form.name}
            onChange={handleChange}
            maxLength={150}
            required
            placeholder="Enter employee name"
          />
        </div>

        <div className="employee-field">
          <label>Email *</label>
          <input
            type="email"
            name="email"
            value={form.email}
            onChange={handleChange}
            maxLength={150}
            required
            placeholder="employee@example.com"
          />
        </div>

        <div className="employee-field">
          <label>Phone</label>
          <input
            name="phone"
            value={form.phone}
            onChange={handleChange}
            maxLength={20}
            placeholder="Enter phone number"
          />
        </div>

        <div className="employee-field">
          <label>Role *</label>
          <input
            name="role"
            value={form.role}
            onChange={handleChange}
            maxLength={50}
            required
            placeholder="Enter employee role"
          />
        </div>

        <div className="employee-field">
          <label>Salary</label>
          <input
            type="number"
            name="salary"
            value={form.salary}
            onChange={handleChange}
            min="0"
            max="9999999999.99"
            step="0.01"
            required
          />
        </div>

        <div className="employee-field">
          <label>Joining Date</label>
          <input
            type="date"
            name="joiningDate"
            value={form.joiningDate}
            onChange={handleChange}
            max={today}
          />
        </div>
      </div>

      <div className="employee-form-actions">
        <button type="button" className="employee-btn employee-btn-light" onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="employee-btn employee-btn-primary" disabled={loading}>
          {loading ? "Saving..." : employee ? "Update Employee" : "Add Employee"}
        </button>
      </div>
    </form>
  );
}

export default EmployeeForm;
