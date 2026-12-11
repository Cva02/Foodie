
import { useState } from "react";
import { useParams } from "react-router-dom";
import {
  Ban,
  CheckCircle2,
  Calendar,
  Mail,
  MapPin,
  Phone,
  UserX,
  UserCheck,
} from "lucide-react";
import { ErrorBox, Loading } from "../components/State.jsx";
import BackLink from "../components/BackLink.jsx";
import Avatar from "../components/Avatar.jsx";
import Badge from "../components/Badge.jsx";
import InfoRow from "../components/InfoRow.jsx";
import OrdersTable from "../components/OrdersTable.jsx";
import ConfirmDialog from "../components/ConfirmDialog.jsx";
import { api } from "../api.js";
import { inr, useFetch } from "../utils.js";

export default function CustomerDetail() {
  const { id } = useParams();
  const { data, error, loading, reload } = useFetch(`/api/customers/${id}`);
  const [busy, setBusy] = useState(false);
  const [showDeactivateConfirm, setShowDeactivateConfirm] = useState(false);
  const [actionError, setActionError] = useState("");

  if (loading && !data) return <Loading />;
  if (error) return <ErrorBox message={error} />;

  const { profile: c, orders } = data;
  const adminDeactivated = Boolean(c.adminDeactivated);
  const blocked = c.status === "BLOCKED" && !adminDeactivated;
  const avg = c.totalOrders ? c.totalSpent / c.totalOrders : 0;

  const toggle = async () => {
    if (adminDeactivated) return;

    setBusy(true);
    setActionError("");
    try {
      await api.patch(
        `/api/customers/${id}/status?value=${blocked ? "ACTIVE" : "BLOCKED"}`
      );
      reload();
    } catch (e) {
      setActionError(e.message);
    } finally {
      setBusy(false);
    }
  };

  const deactivate = async () => {
    setBusy(true);
    setActionError("");
    try {
      await api.delete(`/api/customers/${id}`);
      setShowDeactivateConfirm(false);
      reload();
    } finally {
      setBusy(false);
    }
  };

  const restore = async () => {
    setBusy(true);
    setActionError("");
    try {
      await api.patch(`/api/customers/${id}/restore`);
      reload();
    } catch (e) {
      setActionError(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <BackLink to="/admin/customers">All customers</BackLink>

      <div className="card profile">
        <Avatar src={c.avatar} name={c.name} size={96} />
        <div className="profile-main">
          <div className="profile-title">
            <h2>{c.name}</h2>
            <Badge value={c.status} />
            {adminDeactivated && <Badge value="SUSPENDED" label="Admin deactivated" />}
          </div>
          <div className="muted">Customer ID · {c.id}</div>
          <div className="info-grid">
            <InfoRow icon={Mail} label="Email">
              {c.email}
            </InfoRow>
            <InfoRow icon={Phone} label="Phone">
              {c.phone}
            </InfoRow>
            <InfoRow icon={MapPin} label="Delivery address">
              {c.address}
            </InfoRow>
            <InfoRow icon={Calendar} label="Member since">
              {c.joinedOn}
            </InfoRow>
          </div>
        </div>

        <div className="profile-actions">
          {!adminDeactivated && (
            <>
              <button
                className={blocked ? "btn btn-green" : "btn btn-danger"}
                onClick={toggle}
                disabled={busy}
              >
                {blocked ? (
                  <CheckCircle2 size={16} />
                ) : (
                  <Ban size={16} />
                )}
                {blocked ? "Unblock customer" : "Block customer"}
              </button>

              <button
                className="btn btn-danger"
                onClick={() => setShowDeactivateConfirm(true)}
                disabled={busy}
              >
                <UserX size={16} />
                Deactivate customer
              </button>
            </>
          )}

          {adminDeactivated && (
            <button
              className="btn btn-green"
              onClick={restore}
              disabled={busy}
            >
              <UserCheck size={16} />
              {busy ? "Restoring..." : "Restore customer"}
            </button>
          )}
        </div>
      </div>

      {actionError && <div className="form-error">{actionError}</div>}

      <div className="tiles">
        <div className="tile">
          <span>Total orders</span>
          <strong>{c.totalOrders}</strong>
        </div>
        <div className="tile">
          <span>Total spent</span>
          <strong>{inr(c.totalSpent)}</strong>
        </div>
        <div className="tile">
          <span>Avg. order value</span>
          <strong>{inr(avg)}</strong>
        </div>
        <div className="tile">
          <span>City</span>
          <strong>{c.city}</strong>
        </div>
      </div>

      <div className="card">
        <div className="card-head">
          <h2>Recent orders</h2>
        </div>
        <OrdersTable orders={orders} show={["seller", "rider"]} />
      </div>

      {showDeactivateConfirm && (
        <ConfirmDialog
          title="Deactivate customer?"
          message={`This will prevent ${c.name} from using their customer account. Their orders and history will be preserved, and you can restore the account later.`}
          confirmLabel="Deactivate customer"
          onConfirm={deactivate}
          onClose={() => setShowDeactivateConfirm(false)}
        />
      )}
    </>
  );
}
