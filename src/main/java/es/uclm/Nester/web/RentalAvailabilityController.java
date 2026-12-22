package es.uclm.nester.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.uclm.nester.service.RentalRequestService;
import es.uclm.nester.web.dto.OccupiedPeriodResponse;

@RestController
public class RentalAvailabilityController {

    private final RentalRequestService rentalRequestService;

    public RentalAvailabilityController(
            RentalRequestService rentalRequestService) {
        this.rentalRequestService = rentalRequestService;
    }

    @GetMapping("/api/propiedades/{propertyId}/fechas-ocupadas")
    public List<OccupiedPeriodResponse> getOccupiedPeriods(
            @PathVariable Long propertyId,
            @RequestParam(required = false) Long roomId) {
        return rentalRequestService.getOccupiedPeriods(propertyId, roomId);
    }
}
