import React from 'react';

export default function ProductCard({ product, onOpen }) {
  return (
    <article className="product-card" onClick={() => onOpen(product)}>
      <div className="product-image-wrap">
        <img src={product.imageUrl} alt={product.name} />
        <span className="category-chip">{product.category}</span>
      </div>
      <div className="product-body">
        <h3>{product.name}</h3>
        <p>{product.description}</p>
        <div className="product-meta">
          <span>From ₹{product.variants[0]?.price?.toFixed(0)}</span>
          <span>{product.variants.length} sizes</span>
        </div>
        <button className="btn outline full">Try it on</button>
      </div>
    </article>
  );
}
