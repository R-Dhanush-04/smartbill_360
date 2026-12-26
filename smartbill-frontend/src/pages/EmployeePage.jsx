
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Search, Plus, Pencil, Eye, UserX, Users, RefreshCw, X
} from "lucide-react";
import employeeService from "../services/employeeService";
import EmployeeForm from "../components/employees/EmployeeForm";
import "../styles/employees.css";

function EmployeePage() {
  const role = (localStorage.getItem("role") || "").toUpperCase();
  const isOwner = role === "OWNER";

  const [employees, setEmployees] = useState([]);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [modal, setModal] = useState("");
  const [selectedEmployee, setSelectedEmployee] = useState(null);

  const loadEmployees = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data = await employeeService.getAll();
      setEmployees(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load employees.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
  let active = true;

  const fetchEmployees = async () => {
    try {
      const data = await employeeService.getAll();

      if (active) {
        setEmployees(Array.isArray(data) ? data : []);
      }
    } catch (err) {
      if (active) {
        setError(
          err.response?.data?.message ||
          'Unable to load employees.'
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchEmployees();

  return () => {
    active = false;
  };
}, []);

  const filteredEmployees = useMemo(() => {
    const term = search.trim().toLowerCase();
    if (!term) return employees;

    return employees.filter((employee) =>
      [employee.name, employee.email, employee.phone, employee.role]
        .some((value) => String(value || "").toLowerCase().includes(term))
    );
  }, [employees, search]);

  const closeModal = () => {
    setModal("");
    setSelectedEmployee(null);
  };

  const handleSave = async (payload) => {
    setSaving(true);
    setError("");

    try {
      if (selectedEmployee?.id) {
        await employeeService.update(selectedEmployee.id, payload);
      } else {
        await employeeService.create(payload);
      }

      closeModal();
      await loadEmployees();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save employee.");
    } finally {
      setSaving(false);
    }
  };

  const openEdit = (employee) => {
    setSelectedEmployee(employee);
    setModal("edit");
  };

  const openView = async (employee) => {
    setError("");

    try {
      const details = await employeeService.getById(employee.id);
      setSelectedEmployee(details);
      setModal("view");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load employee details.");
    }
  };

  const handleDeactivate = async (employee) => {
    const confirmed = window.confirm(
      `Deactivate ${employee.name}? This will not permanently delete the employee.`
    );

    if (!confirmed) return;

    setError("");

    try {
      await employeeService.deactivate(employee.id);
      await loadEmployees();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to deactivate employee.");
    }
  };

  return (
    <div className="employee-page">
      <div className="employee-header">
        <div>
          <span className="employee-eyebrow">TEAM MANAGEMENT</span>
          <h1>Employees</h1>
          <p>Manage your business team and employee details.</p>
        </div>

        <div className="employee-header-actions">
          <button className="employee-btn employee-btn-light" onClick={loadEmployees}>
            <RefreshCw size={16} /> Refresh
          </button>

          {isOwner && (
            <button
              className="employee-btn employee-btn-primary"
              onClick={() => {
                setSelectedEmployee(null);
                setModal("create");
              }}
            >
              <Plus size={17} /> Add Employee
            </button>
          )}
        </div>
      </div>

      {error && <div className="employee-alert">{error}</div>}

      <div className="employee-summary">
        <div className="employee-summary-icon"><Users size={22} /></div>
        <div>
          <span>Total employees</span>
          <strong>{employees.length}</strong>
        </div>
      </div>

      <div className="employee-toolbar">
        <div className="employee-search">
          <Search size={18} />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search name, email or role..."
          />
        </div>
        <span className="employee-result-count">
          {filteredEmployees.length} result(s)
        </span>
      </div>

      <div className="employee-table-wrap">
        {loading ? (
          <div className="employee-empty">Loading employees...</div>
        ) : filteredEmployees.length === 0 ? (
          <div className="employee-empty">
            {search ? "No matching employees found." : "No employees available."}
          </div>
        ) : (
          <table className="employee-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Phone</th>
                <th>Role</th>
                <th>Joining Date</th>
                {isOwner && <th>Salary</th>}
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredEmployees.map((employee) => (
                <tr key={employee.id}>
                  <td>
                    <div className="employee-person">
                      <div className="employee-avatar">
                        {(employee.name || "E").charAt(0).toUpperCase()}
                      </div>
                      <div>
                        <strong>{employee.name}</strong>
                        <small>{employee.email}</small>
                      </div>
                    </div>
                  </td>
                  <td>{employee.phone || "—"}</td>
                  <td><span className="employee-role">{employee.role}</span></td>
                  <td>{employee.joiningDate || "—"}</td>
                  {isOwner && (
                    <td>
                      {employee.salary !== null && employee.salary !== undefined
                        ? Number(employee.salary).toLocaleString("en-IN", {
                            style: "currency",
                            currency: "INR"
                          })
                        : "—"}
                    </td>
                  )}
                  <td>
                    <div className="employee-actions">
                      <button title="View" onClick={() => openView(employee)}>
                        <Eye size={17} />
                      </button>

                      {isOwner && (
                        <>
                          <button title="Edit" onClick={() => openEdit(employee)}>
                            <Pencil size={17} />
                          </button>
                          <button
                            title="Deactivate"
                            className="employee-danger-action"
                            onClick={() => handleDeactivate(employee)}
                          >
                            <UserX size={17} />
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {modal && (
        <div className="employee-modal-backdrop" onMouseDown={closeModal}>
          <div className="employee-modal" onMouseDown={(event) => event.stopPropagation()}>
            <div className="employee-modal-header">
              <div>
                <h2>
                  {modal === "create" ? "Add Employee" :
                   modal === "edit" ? "Edit Employee" : "Employee Details"}
                </h2>
                <p>
                  {modal === "view"
                    ? "Employee information"
                    : "Enter the employee information below."}
                </p>
              </div>
              <button className="employee-close" onClick={closeModal}>
                <X size={20} />
              </button>
            </div>

            {modal === "view" ? (
              <div className="employee-details">
                <div><span>Name</span><strong>{selectedEmployee?.name || "—"}</strong></div>
                <div><span>Email</span><strong>{selectedEmployee?.email || "—"}</strong></div>
                <div><span>Phone</span><strong>{selectedEmployee?.phone || "—"}</strong></div>
                <div><span>Role</span><strong>{selectedEmployee?.role || "—"}</strong></div>
                <div><span>Joining Date</span><strong>{selectedEmployee?.joiningDate || "—"}</strong></div>
                {isOwner && selectedEmployee?.salary !== null &&
                  selectedEmployee?.salary !== undefined && (
                    <div>
                      <span>Salary</span>
                      <strong>
                        {Number(selectedEmployee.salary).toLocaleString("en-IN", {
                          style: "currency",
                          currency: "INR"
                        })}
                      </strong>
                    </div>
                  )}
                <div>
                  <span>Created At</span>
                  <strong>
                    {selectedEmployee?.createdAt
                      ? new Date(selectedEmployee.createdAt).toLocaleString("en-IN")
                      : "—"}
                  </strong>
                </div>
              </div>
            ) : (
              <EmployeeForm
                key={modal === "edit" ? selectedEmployee?.id ?? "edit" : "new"}
                employee={modal === "edit" ? selectedEmployee : null}
                onSubmit={handleSave}
                onCancel={closeModal}
                loading={saving}
              />
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default EmployeePage;
