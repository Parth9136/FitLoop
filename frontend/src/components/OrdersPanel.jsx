import React from 'react';

const NEXT_STATUS = {
  CREATED: 'PAID',
  PAID: 'PACKED',
  PACKED: 'SHIPPED',
  SHIPPED: 'DELIVERED'
};

const CLOSED = ['COMPLETED', 'REJECTED', 'CANCELLED'];

export default function OrdersPanel({
  orders,
  returns,
  onClose,
  onAdvance,
  onReturn,
  onExchange,
  onInspect,
  onRefund,
  busyId
}) {
  const returnsByOrder = returns.reduce((acc, item) => {
    acc[item.orderId] = [...(acc[item.orderId] || []), item];
    return acc;
  }, {});

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal orders-modal" onClick={e => e.stopPropagation()}>
        <button className="modal-close" onClick={onClose} aria-label="Close">×</button>
        <div className="studio-modal-head">
          <span className="eyebrow">ORDER &amp; RETURN JOURNEY</span>
          <h2>Your orders</h2>
          <p className="muted">Advance a demo order to delivered, then request a return to see ReturnGuard decide.</p>
        </div>

        {orders.length === 0 && <div className="empty-state"><strong>No orders yet.</strong><p>Add a tried-on size to your bag and check out.</p></div>}

        <div className="order-list">
          {orders.map(order => (
            <article key={order.id} className="order-card">
              <div className="order-head">
                <div>
                  <strong>{order.orderNumber}</strong>
                  <small>{new Date(order.createdAt).toLocaleString()}</small>
                </div>
                <span className={`status-chip status-${order.status.toLowerCase()}`}>{order.status}</span>
              </div>

              <div className="order-items">
                {order.items.map(item => (
                  <div key={item.id} className="order-item">
                    <img src={item.imageUrl} alt={item.productName} />
                    <div>
                      <strong>{item.productName}</strong>
                      <p>{item.size} · {item.colour} · Qty {item.quantity} · ₹{item.unitPrice.toFixed(0)}</p>
                    </div>
                  </div>
                ))}
              </div>

              <div className="order-total">
                <span>Total paid</span>
                <strong>₹{order.totalAmount.toFixed(0)}</strong>
              </div>

              <div className="order-actions">
                {NEXT_STATUS[order.status] && (
                  <button className="btn outline small" disabled={busyId === order.id} onClick={() => onAdvance(order.id, NEXT_STATUS[order.status])}>
                    {NEXT_STATUS[order.status] === 'DELIVERED' ? 'Simulate delivery' : `Move to ${NEXT_STATUS[order.status]}`}
                  </button>
                )}
                {['DELIVERED', 'COMPLETED'].includes(order.status) && (
                  <button className="btn primary small" onClick={() => onReturn(order)}>Request return</button>
                )}
              </div>

              {(returnsByOrder[order.id] || []).length > 0 && (
                <div className="return-list">
                  <span className="eyebrow">RETURN DECISIONS</span>
                  {returnsByOrder[order.id].map(item => (
                    <div key={item.id} className="return-row">
                      <div className="return-row-head">
                        <strong>{item.requestNumber}</strong>
                        <span className={`decision-chip decision-${item.decision.toLowerCase()}`}>{item.decision.replaceAll('_', ' ')}</span>
                      </div>
                      <p>
                        {item.productName} · {item.size} · Qty {item.quantity} · {item.reason.replaceAll('_', ' ')}
                      </p>
                      <div className="risk-line">
                        <span>Risk {item.riskScore}/100 · policy {item.policyVersion}</span>
                        <span className={`status-chip status-${item.status.toLowerCase()}`}>{item.status}</span>
                      </div>
                      {item.reasonCodes.length > 0 && (
                        <div className="reason-chips">
                          {item.reasonCodes.map(code => <span key={code}>{code}</span>)}
                        </div>
                      )}

                      <div className="return-actions">
                        {item.status === 'EXCHANGE_OFFERED' && (
                          <button className="btn outline small" disabled={busyId === item.id} onClick={() => onExchange(item.id)}>Accept exchange</button>
                        )}
                        {!CLOSED.includes(item.status) && item.status !== 'EXCHANGE_OFFERED' && item.status !== 'MANUAL_REVIEW' && (
                          <>
                            <button className="btn ghost small" disabled={busyId === item.id} onClick={() => onInspect(item.id, true)}>Warehouse pass</button>
                            <button className="btn ghost small danger" disabled={busyId === item.id} onClick={() => onInspect(item.id, false)}>Warehouse fail</button>
                          </>
                        )}
                        {item.status === 'MANUAL_REVIEW' && (
                          <button className="btn ghost small" disabled={busyId === item.id} onClick={() => onInspect(item.id, true)}>Review &amp; approve</button>
                        )}
                        {item.status === 'APPROVED' && (
                          <button className="btn ghost small" disabled={busyId === item.id} onClick={() => onRefund(item.id)}>Issue refund</button>
                        )}
                        {item.status === 'COMPLETED' && <span className="done-note">Refund/exchange completed</span>}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </article>
          ))}
        </div>
      </div>
    </div>
  );
}
