
import { useCallback, useEffect, useState } from "react";
import {
  Bell,
  Check,
  CheckCheck,
  Trash2,
  RefreshCw,
  AlertTriangle,
  Package,
  CreditCard,
  FileText,
  Settings,
  Info,
} from "lucide-react";

import notificationService from "../services/notificationService";
import "../styles/notifications.css";

function getNotificationIcon(type) {
  switch (type) {
    case "LOW_STOCK":
      return Package;
    case "PAYMENT_SUCCESS":
    case "PAYMENT_FAILED":
      return CreditCard;
    case "INVOICE_CREATED":
      return FileText;
    case "SUBSCRIPTION":
      return Settings;
    case "SYSTEM":
      return AlertTriangle;
    default:
      return Info;
  }
}

function formatDate(value) {
  if (!value) return "-";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "-";

  return date.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function normalizeNotifications(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;

  return [];
}

function NotificationsPage() {
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [filter, setFilter] = useState("ALL");

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [actionId, setActionId] = useState(null);
  const [markingAll, setMarkingAll] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const loadNotifications = useCallback(async (showLoader = true) => {
    if (showLoader) {
      setLoading(true);
    } else {
      setRefreshing(true);
    }

    setError("");
    setSuccess("");

    try {
      const results = await Promise.allSettled([
        notificationService.getAll(),
        notificationService.getUnreadCount(),
      ]);

      const [listResult, countResult] = results;

      if (listResult.status === "fulfilled") {
        setNotifications(normalizeNotifications(listResult.value));
      } else {
        throw listResult.reason;
      }

      if (countResult.status === "fulfilled") {
        setUnreadCount(Number(countResult.value?.unreadCount ?? 0));
      } else {
        setUnreadCount(0);
        setError("Notifications loaded, but unread count is unavailable.");
      }
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load notifications.");
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
  let active = true;

  const fetchNotifications = async () => {
    setLoading(true);
    setError("");

    try {
      const results = await Promise.allSettled([
        notificationService.getAll(),
        notificationService.getUnreadCount(),
      ]);

      if (!active) return;

      const [listResult, countResult] = results;

      if (listResult.status === "fulfilled") {
        setNotifications(normalizeNotifications(listResult.value));
      } else {
        throw listResult.reason;
      }

      if (countResult.status === "fulfilled") {
        setUnreadCount(Number(countResult.value?.unreadCount ?? 0));
      } else {
        setUnreadCount(0);
        setError("Notifications loaded, but unread count is unavailable.");
      }
    } catch (err) {
      if (active) {
        setError(
          err.response?.data?.message || "Unable to load notifications."
        );
      }
    } finally {
      if (active) {
        setLoading(false);
      }
    }
  };

  fetchNotifications();

  return () => {
    active = false;
  };
}, []);

  const handleMarkAsRead = async (notification) => {
    if (notification.readStatus || actionId !== null || markingAll) return;

    setActionId(notification.id);
    setError("");
    setSuccess("");

    try {
      await notificationService.markAsRead(notification.id);

      setNotifications((previous) =>
        previous.map((item) =>
          item.id === notification.id
            ? { ...item, readStatus: true }
            : item
        )
      );

      setUnreadCount((previous) => Math.max(0, previous - 1));
      setSuccess("Notification marked as read.");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to mark notification as read.");
    } finally {
      setActionId(null);
    }
  };

  const handleMarkAllAsRead = async () => {
    if (unreadCount === 0 || markingAll || actionId !== null) return;

    setMarkingAll(true);
    setError("");
    setSuccess("");

    try {
      await notificationService.markAllAsRead();

      setNotifications((previous) =>
        previous.map((item) => ({
          ...item,
          readStatus: true,
        }))
      );

      setUnreadCount(0);
      setSuccess("All notifications marked as read.");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to mark all notifications as read.");
    } finally {
      setMarkingAll(false);
    }
  };

  const handleDelete = async (notificationId) => {
    if (actionId !== null || markingAll) return;

    const confirmed = window.confirm("Are you sure you want to delete this notification?");

    if (!confirmed) return;

    setActionId(notificationId);
    setError("");
    setSuccess("");

    try {
      const notification = notifications.find((item) => item.id === notificationId);

      await notificationService.delete(notificationId);

      setNotifications((previous) =>
        previous.filter((item) => item.id !== notificationId)
      );

      if (notification && !notification.readStatus) {
        setUnreadCount((previous) => Math.max(0, previous - 1));
      }

      setSuccess("Notification deleted.");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to delete notification.");
    } finally {
      setActionId(null);
    }
  };

  const filteredNotifications = notifications.filter((item) => {
    if (filter === "UNREAD") return !item.readStatus;
    if (filter === "READ") return item.readStatus;

    return true;
  });

  return (
    <div className="notifications-page">
      <div className="notifications-header">
        <div>
          <span className="notifications-eyebrow">SMARTBILL 360</span>
          <h1>Notifications</h1>
          <p>Stay updated with important business activities.</p>
        </div>

        <button type="button" className="notification-refresh-button" onClick={() => loadNotifications(false)} disabled={refreshing || loading}>
          <RefreshCw size={17} />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <section className="notification-summary">
        <div className="notification-summary-icon">
          <Bell size={22} />
        </div>

        <div>
          <span>Unread Notifications</span>
          <strong>{unreadCount}</strong>
        </div>

        <button type="button" className="mark-all-button" onClick={handleMarkAllAsRead} disabled={unreadCount === 0 || markingAll || actionId !== null}>
          <CheckCheck size={17} />
          {markingAll ? "Updating..." : "Mark all as read"}
        </button>
      </section>

      {error && (
        <div className="notification-alert error" role="alert">
          {error}
        </div>
      )}

      {success && (
        <div className="notification-alert success" role="status">
          {success}
        </div>
      )}

      <section className="notification-list-card">
        <div className="notification-list-header">
          <div>
            <h2>Recent Notifications</h2>
            <p>Latest notifications from your business.</p>
          </div>

          <div className="notification-filters">
            {["ALL", "UNREAD", "READ"].map((item) => (
              <button type="button" key={item} className={filter === item ? "active" : ""} onClick={() => setFilter(item)}>
                {item === "ALL" ? "All" : item === "UNREAD" ? "Unread" : "Read"}
              </button>
            ))}
          </div>
        </div>

        {loading ? (
          <div className="notification-empty">Loading notifications...</div>
        ) : filteredNotifications.length === 0 ? (
          <div className="notification-empty">
            <Bell size={35} />
            <strong>No notifications found</strong>
            <span>
              {filter === "UNREAD" ? "You have no unread notifications." : "There are no notifications to display."}
            </span>
          </div>
        ) : (
          <div className="notification-list">
            {filteredNotifications.map((notification) => {
              const Icon = getNotificationIcon(notification.type);
              const isUnread = !notification.readStatus;
              const isBusy = actionId === notification.id;

              return (
                <article className={`notification-item ${isUnread ? "unread" : ""}`} key={notification.id}>
                  <div className="notification-item-icon">
                    <Icon size={20} />
                  </div>

                  <div className="notification-item-content">
                    <div className="notification-item-title">
                      <h3>{notification.title || "Notification"}</h3>
                      {isUnread && <span className="unread-indicator">Unread</span>}
                    </div>

                    <p>{notification.message || ""}</p>

                    <time dateTime={notification.createdAt || undefined}>
                      {formatDate(notification.createdAt)}
                    </time>
                  </div>

                  <div className="notification-item-actions">
                    {!notification.readStatus && (
                      <button type="button" title="Mark as read" aria-label="Mark notification as read" onClick={() => handleMarkAsRead(notification)} disabled={isBusy || actionId !== null || markingAll}>
                        <Check size={17} />
                      </button>
                    )}

                    <button type="button" className="delete-notification-button" title="Delete notification" aria-label="Delete notification" onClick={() => handleDelete(notification.id)} disabled={isBusy || actionId !== null || markingAll}>
                      <Trash2 size={17} />
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}

export default NotificationsPage;
