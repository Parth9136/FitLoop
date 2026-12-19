import React from 'react';

export default function CartDrawer({ cart, onClose, onRemove, onCheckout, busy }) {
  const items = cart?.items || [];

  return (
    <div className="drawer-backdrop" onClick={onClose}>
      <aside className="cart-drawer" onClick={e => e.stopPropagation()}>
        <div className="drawer-head">
          <div>
            <span className="eyebrow">YOUR BAG</span>
            <h2>{items.length} item{items.length === 1 ? '' : 's'}</h2>
          </div>
          <button className="modal-close inline" onClick={onClose} aria-label="Close">×</button>
        </div>

        {items.length === 0 ? (
          <div className="empty-state">
            <strong>Your bag is empty</strong>
            <p>Try a product on first, then add the size that feels right.</p>
          </div>
        ) : (
          <div className="cart-items">
            {items.map(item => (
              <article key={item.id} className="cart-item">
                <img src={item.imageUrl} alt={item.productName} />
                <div>
                  <strong>{item.productName}</strong>
                  <p>{item.size} · {item.colour} · Qty {item.quantity}</p>
                  <span>₹{item.lineTotal.toFixed(0)}</span>
                </div>
                <button className="link-danger" onClick={() => onRemove(item.id)}>Remove</button>
              </article>
            ))}
          </div>
        )}

        <div className="drawer-footer">
          <div className="total-row">
            <span>Total</span>
            <strong>₹{(cart?.total || 0).toFixed(0)}</strong>
          </div>
          <small className="fine-print">Checkout is idempotent. Repeating the click will not create a second order.</small>
          <button className="btn primary full large" disabled={!items.length || busy} onClick={onCheckout}>
            {busy ? 'Placing order…' : 'Checkout'}
          </button>
        </div>
      </aside>
    </div>
  );
}
