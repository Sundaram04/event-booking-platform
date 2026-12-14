package com.eventbooking.event_booking_platform;

public class EventResponse {
	private Long id;
	private String title;
	private String description;
	private String date;
	private String location;
	private double price;
	private int capacity;
	private int availableSeats;
	private boolean published = true;

	public EventResponse() {
	}

	public EventResponse(Long id, String title, String description, String date, String location, double price,
			int capacity) {
		super();
		this.id = id;
		this.title = title;
		this.description = description;
		this.date = date;
		this.location = location;
		this.price = price;
		this.capacity = capacity;
		this.availableSeats = capacity;
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public String getDate() {
		return date;
	}

	public String getLocation() {
		return location;
	}

	public double getPrice() {
		return price;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public void setDate(String date) {
		this.date = date;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public void setPrice(double price) {
		this.price = price;
	}

	public int getCapacity() {
		return capacity;
	}

	public boolean isPublished() {
		return published;
	}

	public void setPublished(boolean published) {
		this.published = published;
	}

	public int getAvailableSeats() {
		return availableSeats;
	}

	public void setAvailableSeats(int availableSeats) {
		this.availableSeats = availableSeats;
	}

	public void setCapacity(int capacity) {
		this.capacity = capacity;
		this.availableSeats = capacity;
	}

}
