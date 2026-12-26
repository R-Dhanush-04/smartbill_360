
import { useState } from 'react';

function CustomerFormContent({
  customer,
  onSubmit,
  onCancel,
  loading
}) {
  const [form, setForm] = useState(() => ({
    name: customer?.name || '',
    phone: customer?.phone || '',
    email: customer?.email || '',
    address: customer?.address || ''
  }));

  const [error, setError] = useState('');

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: value }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    setError('');

    const name = form.name.trim();
    const phone = form.phone.trim();
    const email = form.email.trim();
    const address = form.address.trim();

    if (!name || !phone) {
      setError('Customer name and phone number are required.');
      return;
    }

    if (name.length > 150) {
      setError('Customer name cannot exceed 150 characters.');
      return;
    }

    if (phone.length < 10 || phone.length > 15) {
      setError('Phone number must contain 10 to 15 characters.');
      return;
    }

    if (
      email &&
      (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ||
        email.length > 150)
    ) {
      setError('Enter a valid email address.');
      return;
    }

    if (address.length > 255) {
      setError('Address cannot exceed 255 characters.');
      return;
    }

    onSubmit({
      name,
      phone,
      email: email || null,
      address: address || null
    });
  };

  return (
    <form className="customer-form" onSubmit={handleSubmit}>
      {error && <div className="customer-alert">{error}</div>}

      <div className="customer-form-grid">
        <div className="customer-field">
          <label>Customer Name *</label>
          <input
            name="name"
            value={form.name}
            onChange={handleChange}
            maxLength={150}
            required
            placeholder="Enter customer name"
          />
        </div>

        <div className="customer-field">
          <label>Phone Number *</label>
          <input
            name="phone"
            value={form.phone}
            onChange={handleChange}
            minLength={10}
            maxLength={15}
            required
            placeholder="10 to 15 characters"
          />
        </div>

        <div className="customer-field">
          <label>Email Address</label>
          <input
            type="email"
            name="email"
            value={form.email}
            onChange={handleChange}
            maxLength={150}
            placeholder="customer@example.com"
          />
        </div>

        <div className="customer-field customer-full-width">
          <label>Address</label>
          <textarea
            name="address"
            value={form.address}
            onChange={handleChange}
            maxLength={255}
            rows={3}
            placeholder="Enter customer address"
          />
        </div>
      </div>

      <div className="customer-form-actions">
        <button
          type="button"
          className="customer-btn customer-btn-light"
          onClick={onCancel}
        >
          Cancel
        </button>

        <button
          type="submit"
          className="customer-btn customer-btn-primary"
          disabled={loading}
        >
          {loading ? 'Saving...' : customer ? 'Update Customer' : 'Add Customer'}
        </button>
      </div>
    </form>
  );
}

function CustomerForm(props) {
  return (
    <CustomerFormContent
      key={JSON.stringify(props.customer ?? null)}
      {...props}
    />
  );
}

export default CustomerForm;
