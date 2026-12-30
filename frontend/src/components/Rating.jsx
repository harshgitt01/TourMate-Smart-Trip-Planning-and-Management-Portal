/** Star rating with a text alternative. `reviews` adds the number of reviews. */
const Rating = ({ value, reviews }) => (
  <span className="rating">
    <span className="stars" role="img" aria-label={`Rated ${Number(value.toFixed(1))} out of 5`}>
      {'★'.repeat(Math.round(value))}<span className="empty">{'★'.repeat(5 - Math.round(value))}</span>
    </span>
    {reviews !== undefined && <span>{value.toFixed(1)} ({reviews})</span>}
  </span>
)

export default Rating
