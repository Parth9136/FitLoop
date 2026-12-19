import React, { useState } from 'react';

const REASONS = ['WRONG_SIZE', 'TOO_SMALL', 'TOO_LARGE', 'NOT_AS_EXPECTED', 'DAMAGED_ON_ARRIVAL'];
const SCENES = ['festival', 'wedding', 'office', 'casual'];

export default function ReturnModal({ order, onClose, onSubmit, busy }) {
  const [itemId, setItemId] = useState(order.items.find(i => i.returnableQuantity > 0)?.id || '');
  const [quantity, setQuantity] = useState(1);
  const [reason, setReason] = useState('WRONG_SIZE');
  const [scene, setScene] = useState('festival');

  const selected = order.items.find(i => i.id === Number(itemId));

  function submit(event) {
    event.preventDefault();
    onSubmit({
      orderId: order.id,
      orderItemId: Number(itemId),
      quantity: Number(quantity),
      reason,
      sceneId: scene
    });
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal return-modal" onClick={e => e.stopPropagation()} onSubmit={submit}>
        <button type="button" className="modal-close" onClick={onClose} aria-label="Close">×</button>
        <div className="studio-modal-head">
          <span className="eyebrow">RETURNGUARD</span>
          <h2>Request a return</h2>
          <p className="muted">Order {order.orderNumber} · we will score this fairly using your try-on history and SKU fit feedback.</p>
        </div>

        <label className="field-label">
          Item
          <select value={itemId} onChange={e => setItemId(e.target.value)} required>
            {order.items.filter(i => i.returnableQuantity > 0).map(item => (
              <option key={item.id} value={item.id}>
                {item.productName} · {item.size} · returnable {item.returnableQuantity}
              </option>
            ))}
          </select>
        </label>

        <div className="field-row">
          <label className="field-label">
            Quantity
            <input type="number" min="1" max={selected?.returnableQuantity || 1} value={quantity} onChange={e => setQuantity(e.target.value)} />
          </label>
          <label className="field-label">
            Reason
            <select value={reason} onChange={e => setReason(e.target.value)}>
              {REASONS.map(value => <option key={value} value={value}>{value.replaceAll('_', ' ')}</option>)}
            </select>
          </label>
        </div>

        <label className="field-label">
          Occasion you bought it for
          <div className="scene-row">
            {SCENES.map(value => (
              <button type="button" key={value} className={`scene-btn ${scene === value ? 'active' : ''}`} onClick={() => setScene(value)}>
                {value}
              </button>
            ))}
          </div>
        </label>

        <div className="return-note">
          Genuine sizing issues are routed to exchange first. Worn items with tags removed are rejected only after warehouse inspection.
        </div>

        <button className="btn primary full large" disabled={!itemId || busy}>
          {busy ? 'Evaluating return…' : 'Submit return request'}
        </button>
      </form>
    </div>
  );
}
