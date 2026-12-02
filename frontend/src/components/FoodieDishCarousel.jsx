import { useCallback, useState } from "react";
import FoodieDishAnimation from "./FoodieDishAnimation.jsx";
import "./FoodieDishCarousel.css";

const DISHES = [
  {
    name: "Signature Biryani",
    category: "RICH & AROMATIC",
    image: "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=500&q=85",
  },
  {
    name: "Basil Margherita",
    category: "FRESH FROM THE OVEN",
    image: "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?auto=format&fit=crop&w=500&q=85",
  },
  {
    name: "Tandoori Chicken",
    category: "FULL OF FLAVOUR",
    image: "https://images.unsplash.com/photo-1599487488170-d11ec9c172f0?auto=format&fit=crop&w=500&q=85",
  },
  {
    name: "Green Goddess Bowl",
    category: "FRESH & WHOLESOME",
    image: "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?auto=format&fit=crop&w=500&q=85",
  },
];

export default function FoodieDishCarousel() {
  const [activeIndex, setActiveIndex] = useState(0);

  const handleDishChange = useCallback((nextIndex) => {
    setActiveIndex(nextIndex);
  }, []);

  return (
    <section className="foodie-dish-carousel" aria-label="Featured food showcase">
      <div className="fdc-heading">
        <span>MADE TO MAKE YOU HUNGRY</span>
        <h2>A little taste of <strong>happiness.</strong></h2>
        <p>Discover the dishes that make every craving special.</p>
      </div>

      <div className="fdc-stage">
        {DISHES.map((dish, index) => {
          let offset = index - activeIndex;

          if (offset > 1) offset -= DISHES.length;
          if (offset < -1) offset += DISHES.length;

          return (
            <div
              key={dish.name}
              className={`fdc-side-card ${offset === 0 ? "fdc-active" : ""}`}
              style={{
                "--fdc-offset": offset,
                zIndex: 3 - Math.abs(offset),
              }}
              aria-hidden="true"
            >
              <img src={dish.image} alt="" loading="lazy" />
              <div className="fdc-side-caption">
                <span>{dish.category}</span>
                <strong>{dish.name}</strong>
              </div>
            </div>
          );
        })}

        <div className="fdc-centre">
          <FoodieDishAnimation onDishChange={handleDishChange} />
        </div>
      </div>

      <div className="fdc-current">
        <span>NOW SHOWCASING</span>
        <strong>{DISHES[activeIndex].name}</strong>
        <div className="fdc-dots" aria-hidden="true">
          {DISHES.map((dish, index) => (
            <i
              key={dish.name}
              className={index === activeIndex ? "active" : ""}
            />
          ))}
        </div>
      </div>
    </section>
  );
}
