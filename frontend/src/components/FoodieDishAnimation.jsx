import { useEffect, useState } from "react";
import "./FoodieDishAnimation.css";

const DISHES = [
  {
    id: "biryani",
    name: "Signature Biryani",
    kitchen: "THE SPICE KITCHEN",
    image: "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=700&q=85",
  },
  {
    id: "pizza",
    name: "Basil Margherita",
    kitchen: "THE PIZZA STUDIO",
    image: "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?auto=format&fit=crop&w=700&q=85",
  },
  {
    id: "chicken",
    name: "Tandoori Chicken",
    kitchen: "THE SPICE KITCHEN",
    image: "https://images.unsplash.com/photo-1599487488170-d11ec9c172f0?auto=format&fit=crop&w=700&q=85",
  },
  {
    id: "greens",
    name: "Green Goddess Bowl",
    kitchen: "GREENHOUSE KITCHEN",
    image: "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?auto=format&fit=crop&w=700&q=85",
  },
];

export default function FoodieDishAnimation({
  className = "",
  onDishClick,
  controlledIndex = null,
  onDishChange,
}) {
  const [dishIndex, setDishIndex] = useState(0);
  const [failedImages, setFailedImages] = useState({});
  const [lid, setLid] = useState("open");

  const activeIndex =
    controlledIndex !== null
      ? (controlledIndex + DISHES.length) % DISHES.length
      : dishIndex;

  const dish = DISHES[activeIndex];

  useEffect(() => {
    if (controlledIndex !== null) {
      setDishIndex(activeIndex);
      setLid("open");
    }
  }, [controlledIndex, activeIndex]);

  useEffect(() => {
    if (controlledIndex !== null) return undefined;

    const delay =
      lid === "open" ? 5500 : lid === "closed" ? 350 : 900;

    const timer = window.setTimeout(() => {
      if (lid === "open") {
        setLid("closing");
      } else if (lid === "closing") {
        const nextIndex = (activeIndex + 1) % DISHES.length;
        setDishIndex(nextIndex);
        onDishChange?.(nextIndex);
        setLid("closed");
      } else if (lid === "closed") {
        setLid("opening");
      } else {
        setLid("open");
      }
    }, delay);

    return () => window.clearTimeout(timer);
  }, [lid, activeIndex, controlledIndex, onDishChange]);

  return (
    <div
      className={`foodie-animation ${className}`}
      aria-label={`${dish.name} food animation`}
    >
      <div className="fa-steam" aria-hidden="true">
        <i className="fa-steam-one" />
        <i className="fa-steam-two" />
        <i className="fa-steam-three" />
      </div>

      <button
        type="button"
        className="fa-plate"
        onClick={() => onDishClick?.(dish)}
        aria-label={`View ${dish.name}`}
      >
        <span className="fa-plate-surface">
          <span className="fa-plate-rim">
            <span className="fa-bowl-food">
              {DISHES.map((item, index) => (
                !failedImages[item.id] && (
                  <img
                    key={item.id}
                    className={index === activeIndex ? "is-visible" : ""}
                    src={item.image}
                    onError={() =>
                      setFailedImages((previous) => ({
                        ...previous,
                        [item.id]: true,
                      }))
                    }
                    alt=""
                  />
                )
              ))}
            </span>
          </span>
        </span>

        <span className={`fa-cloche fa-lid-${lid}`} aria-hidden="true">
          <i className="fa-cloche-handle" />
          <i className="fa-cloche-shine" />
        </span>
      </button>

      <div className="fa-kitchen-ticket" aria-hidden="true">
        <span>KITCHEN TICKET</span>
        <strong>{dish.kitchen}</strong>
        <small>Preparing: {dish.name}</small>
        <i />
        <b>READY</b>
      </div>

      <div className="fa-dish-label">
        <small>CHEF'S SPECIAL</small>
        <strong>{dish.name}</strong>
        <span>Freshly prepared with care</span>
      </div>
    </div>
  );
}
