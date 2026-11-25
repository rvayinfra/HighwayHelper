//package com.startup.HighwayHelper.maps;
//
//import java.io.IOException;
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;
//import java.util.stream.Collectors;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import com.google.maps.DistanceMatrixApi;
//import com.google.maps.GeoApiContext;
//import com.google.maps.errors.ApiException;
//import com.google.maps.model.DistanceMatrix;
//import com.google.maps.model.DistanceMatrixElement;
//import com.google.maps.model.DistanceMatrixRow;
//import com.google.maps.model.LatLng;
//import com.google.maps.model.TravelMode;
//import com.google.maps.model.Unit;
//import com.startup.HighwayHelper.dto.BusinessDTO;
//import com.startup.HighwayHelper.mongo.model.Distance;
//import com.startup.HighwayHelper.mongo.model.Location;
//
//@Service
//public class GMServices {
//
//	// Grace time in seconds which would be the considered to check whether a point
//	// lies in the route
//	private static long GRACE_TIME = 600;
//
//	// Grace distance in meters which would be the considered to check whether a
//	// point lies in the route
//	private static long GRACE_DISTANCE = 2000;
//
//	@Autowired
//	GeoApiContext geoAPIContext;
//
//	/***
//	 * Filters the supplied points and return the points which are on the way from
//	 * orgin to destination. To be precise it calculates the time of delay with the
//	 * points and if there is no delay it is considered on the way of the route.
//	 * 
//	 * @param origin
//	 * @param destination
//	 * @param businessDTOList
//	 * @return
//	 */
//	public List<BusinessDTO> filterPointsOnTheWay(Location origin, Location destination,
//			List<BusinessDTO> businessDTOList) {
//
//		try {
//
//			List<Location> points = businessDTOList.stream().map((business) -> business.getAddress().getLocation())
//					.toList();
//
//			List<Location> origins = new ArrayList<>();
//			List<Location> destinations = new ArrayList<>();
//
//			List<Distance> distancesList = new ArrayList<>();
//
//			// Lets calculate distance between the points from origin and destination
//			origins.add(origin);
//			origins.addAll(points);
//
//			// Only one destination point
//			destinations.add(destination);
//
//			distancesList.addAll(populateDistancesAndTimes(origins, destinations));
//
//			// Lets find the distances of all the points from origin then only one origin
//			// would be supplied
//			origins.clear();
//			origins.add(origin);
//
//			destinations.clear();
//			destinations.addAll(points);
//
//			distancesList.addAll(populateDistancesAndTimes(origins, destinations));
//
//			// Total destination time would be from origin to destination
//			Distance finalDistance = distancesList.stream().filter((distance) -> {
//				return (distance.getStart().equals(origin) && distance.getEnd().equals(destination));
//			}).findFirst().get();
//
//			return filterDistanceList(finalDistance, distancesList, points , businessDTOList);
//
//		} catch (Exception e) {
//			// TODO: handle exception
//		}
//		return Arrays.asList();
//
//	}
//
//	/***
//	 * 
//	 * Here each point distance from origin and destination is summed up and if it
//	 * falls in the range of grace distance from origin to destination is calculated
//	 * and those values are returned.
//	 * 
//	 * @param endToEndDistance
//	 * @param distanceList
//	 * @param points
//	 * @return
//	 */
//	private List<BusinessDTO> filterDistanceList(Distance endToEndDistance, List<Distance> distanceList,
//			List<Location> points, List<BusinessDTO> businessDTOList) {
//
//		List<BusinessDTO> filteredBusinessList = new ArrayList<>();
//
//		points.forEach(point -> {
//			List<Distance> distances = distanceList.stream()
//					.filter(distance -> distance.getStart().equals(point) || distance.getEnd().equals(point))
//					.collect(Collectors.toList());
//
//			long sumOfSegmentDistances = distances.get(0).getDistance() + distances.get(1).getDistance();
//			long sumOfSegmentTimes = distances.get(0).getTime() + distances.get(1).getTime();
//
//			if ((((endToEndDistance.getDistance() - GRACE_DISTANCE) <= sumOfSegmentDistances)
//					&& (sumOfSegmentDistances <= (endToEndDistance.getDistance() + GRACE_DISTANCE)))
//					&& (((endToEndDistance.getTime() - GRACE_TIME) <= sumOfSegmentTimes)
//							&& (sumOfSegmentTimes <= (endToEndDistance.getTime() + GRACE_TIME)))) {
//
//				// Get the corresponding business Object from the list
//				BusinessDTO business = businessDTOList.stream().filter((bus) -> {
//					return bus.getAddress().getLocation().equals(point);
//				}).findFirst().get();
//
//				business.setDistanceFromOrigin(
//						distances.stream().filter(distance -> distance.getStart().equals(endToEndDistance.getStart())
//								&& distance.getEnd().equals(point)).findFirst().get().getDistance());
//				business.setExtraDistanceToBeCovered(sumOfSegmentDistances - endToEndDistance.getDistance());
//				business.setExtraTimeWouldBeTaken(sumOfSegmentTimes - endToEndDistance.getTime());
//
//				filteredBusinessList.add(business);
//			}
//
//		});
//
//		return filteredBusinessList;
//	}
//
//	private List<Distance> populateDistancesAndTimes(List<Location> origins, List<Location> destinations) {
//
//		List<Distance> distances = new ArrayList<>();
//
//		try {
//
//			DistanceMatrix distanceMatrix = invokeDistanceMatrixAPI(origins, destinations);
//			DistanceMatrixRow[] rows = distanceMatrix.rows;
////			System.out.println("rows : "+rows);
//			int row = 0;
//			for (Location org : origins) {
//				int element = 0;
//				for (Location dest : destinations) {
//
//					Distance distance = new Distance();
//					distance.setStart(org);
//					distance.setEnd(dest);
//					DistanceMatrixElement dme = rows[row].elements[element];
////					System.out.println("row element : "+dme);
//					distance.setDistance(dme.distance.inMeters);
//					distance.setTime(dme.duration.inSeconds);
////					System.out.println("row distance : "+ distance);
//					distances.add(distance);
//
//					element++;
//				}
//				row++;
//			}
//
//		} catch (Exception e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//		return distances;
//	}
//
//	/***
//	 * Invoking the google distance matrix api with all the points shared across
//	 * origins and destinations
//	 * 
//	 * @param origins
//	 * @param destination
//	 * @return
//	 * @throws Exception
//	 */
//	private DistanceMatrix invokeDistanceMatrixAPI(List<Location> origins, List<Location> destination)
//			throws Exception {
//
//		try {
//
//			List<LatLng> orginLatLongs = new ArrayList<>();
//			List<LatLng> destLatLongs = new ArrayList<>();
//
//			origins.forEach(x -> {
//				orginLatLongs.add(new LatLng(x.getLatitude(), x.getLongitude()));
//			});
//
//			destination.forEach(x -> {
//				destLatLongs.add(new LatLng(x.getLatitude(), x.getLongitude()));
//			});
//
//			DistanceMatrix distanceMatrix = DistanceMatrixApi.newRequest(geoAPIContext)
//					.origins(orginLatLongs.stream().toArray(LatLng[]::new))
//					.destinations(destLatLongs.stream().toArray(LatLng[]::new)).units(Unit.METRIC)
//					.mode(TravelMode.DRIVING).await();
//
//			return distanceMatrix;
//
//		} catch (ApiException e) {
//			throw new Exception();
//		} catch (InterruptedException e) {
//			throw new Exception();
//		} catch (IOException e) {
//			throw new Exception();
//		}
//	}
//
//}
