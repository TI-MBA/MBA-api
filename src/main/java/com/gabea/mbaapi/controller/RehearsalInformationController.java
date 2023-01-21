package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.service.RehearsalInformationService;
import com.gabea.mbaapi.service.RehearsalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@RestController
@RequestMapping("/api/rehearsal-info")
@RequiredArgsConstructor
public class RehearsalInformationController {

    private final RehearsalInformationService informationService;
    private final RehearsalService rehearsalService;

    @GetMapping("/presence-count")
    public ResponseEntity<Object> getUsersPresenceCount(@RequestParam String initialDate, @RequestParam String finalDate) throws ParseException {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        Date initialDateFormat = formatter.parse(initialDate);
        Date finalDateFormat = formatter.parse(finalDate);

        return ResponseEntity.ok(informationService.findAllUsersWithPresenceCount(initialDateFormat, finalDateFormat));
    }

    @GetMapping("/rehearsal-presence-count")
    public ResponseEntity<Object> getRehearsalPresenceCount(@RequestParam String initialDate, @RequestParam String finalDate, @RequestParam int percentage) throws ParseException {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        Date initialDateFormat = formatter.parse(initialDate);
        Date finalDateFormat = formatter.parse(finalDate);

        return ResponseEntity.ok(rehearsalService.findRehearsalCount(initialDateFormat, finalDateFormat, percentage));
    }

}
