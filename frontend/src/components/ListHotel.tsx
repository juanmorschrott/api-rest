import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import type { Hotel } from '../models/Hotel';
import { hotelService } from '../services/HotelService';

export default function ListHotel() {
  const [hotels, setHotels] = useState<Hotel[]>([]);
  const [search, setSearch] = useState('');
  const [name, setName] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [reload, setReload] = useState(0);
  const navigate = useNavigate();

  useEffect(() => {
    const timer = setTimeout(() => {
      setName(search);
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    let cancelled = false;
    hotelService
      .getHotels({ name: name || undefined, page, size: 20 })
      .then(data => {
        if (cancelled) return;
        setHotels(data.content);
        setTotalPages(data.totalPages);
      })
      .catch(error => console.error('Error fetching hotels:', error));
    return () => {
      cancelled = true;
    };
  }, [name, page, reload]);

  const deleteHotel = async (hotel: Hotel) => {
    try {
      await hotelService.deleteHotel(hotel.hotelId);
      setReload(r => r + 1);
    } catch (error) {
      console.error('Error deleting hotel:', error);
    }
  };

  const editHotel = (hotel: Hotel) => {
    navigate(`/edit-hotel/${hotel.hotelId}`);
  };

  const hotelDetails = (hotel: Hotel) => {
    navigate(`/hotel-detail/${hotel.hotelId}`);
  };

  const addHotel = () => {
    navigate('/add-hotel');
  };

  return (
    <div id="list-hotel" className="container-fluid">
      <h2>Hotel Details</h2>
      <hr />
      <button className="btn btn-primary" onClick={addHotel}>Add Hotel</button>
      <hr />
      <input
        type="search"
        className="form-control mb-3"
        placeholder="Search by name"
        value={search}
        onChange={e => setSearch(e.target.value)}
      />
      <div className="table-responsive">
        <table className="table table-striped align-middle">
          <thead>
            <tr>
              <th className="d-none">Id</th>
              <th>Name</th>
              <th>Address</th>
              <th>Latitude</th>
              <th>Longitude</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {hotels.map(hotel => (
              <tr key={hotel.hotelId}>
                <td className="d-none">{hotel.hotelId}</td>
                <td>{hotel.name}</td>
                <td>{hotel.address}</td>
                <td>{hotel.latitude}</td>
                <td>{hotel.longitude}</td>
                <td>
                  <button className="btn btn-warning me-2" onClick={() => deleteHotel(hotel)}>Delete</button>
                  <button className="btn btn-secondary me-2" onClick={() => editHotel(hotel)}>Edit</button>
                  <button className="btn btn-primary me-2" onClick={() => hotelDetails(hotel)}>Details</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="d-flex align-items-center gap-3">
        <button className="btn btn-outline-secondary" disabled={page <= 0} onClick={() => setPage(page - 1)}>Previous</button>
        <span>Page {page + 1} of {Math.max(totalPages, 1)}</span>
        <button className="btn btn-outline-secondary" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Next</button>
      </div>
    </div>
  );
}
