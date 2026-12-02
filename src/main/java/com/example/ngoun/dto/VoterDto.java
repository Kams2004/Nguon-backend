package com.example.ngoun.dto;

import java.time.LocalDateTime;

/** flag / flagLabel: null for a clean vote, else see VoteSuspicion.Flag; suspect = counted out of "valid votes". */
public record VoterDto(String email, LocalDateTime verifiedAt, String flag, String flagLabel, boolean suspect) {}
