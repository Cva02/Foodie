import Badge from "./Badge.jsx";
import { inr } from "../utils.js";
import { useState } from "react";
import { api } from "../api";
import { useToast } from "../context.jsx";

/** Reusable order list. Pass the columns you want to show. */
export default function OrdersTable({ orders, show = [] }) {
    const toast = useToast();
  const [downloadingInvoiceId, setDownloadingInvoiceId] = useState(null);

  const downloadInvoice = async (order) => {
    setDownloadingInvoiceId(order.invoiceOrderId);

    try {
      const blob = await api.getBlob(
        `/orders/${order.invoiceOrderId}/invoice`
      );

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;
      link.download = `Foodie-Invoice-${order.orderNumber}.pdf`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.setTimeout(() => window.URL.revokeObjectURL(url), 1000);
      toast("Invoice downloaded successfully", "ok");
    } catch (error) {
      toast(error.message || "Unable to download invoice", "error");
    } finally {
      setDownloadingInvoiceId(null);
    }
  };
  if (!orders.length) {
    return <div className="empty">No orders yet.</div>;
  }
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>Order</th>
            {show.includes("customer") && <th>Customer</th>}
            {show.includes("seller") && <th>Restaurant</th>}
            {show.includes("rider") && <th>Rider</th>}
            <th>Items</th>
            <th>Amount</th>
            <th>Payment</th>
            <th>Status</th>
            <th>Placed</th>
            {orders.some((o) => o.invoiceOrderId) && <th>Invoice</th>}
          </tr>
        </thead>
        <tbody>
          {orders.map((o) => (
            <tr key={o.id}>
              <td className="strong">{o.orderNumber || o.id}</td>
              {show.includes("customer") && <td>{o.customerName}</td>}
              {show.includes("seller") && <td>{o.sellerName}</td>}
              {show.includes("rider") && <td>{o.riderName || <span className="muted">Not assigned</span>}</td>}
              <td className="items-cell">{o.items}</td>
              <td className="strong">{inr(o.amount)}</td>
              <td>{o.payment}</td>
              <td>
                <Badge value={o.status} />
              </td>
              <td className="muted nowrap">{o.placedAt}</td>
              {orders.some((item) => item.invoiceOrderId) && (
  <td>
    {o.invoiceOrderId ? (
      <button
        className="btn btn-sm"
        onClick={() => downloadInvoice(o)}
        disabled={downloadingInvoiceId === o.invoiceOrderId}
      >
        {downloadingInvoiceId === o.invoiceOrderId
          ? "Downloading..."
          : "Download PDF"}
      </button>
    ) : (
      <span className="muted">—</span>
    )}
  </td>
)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
