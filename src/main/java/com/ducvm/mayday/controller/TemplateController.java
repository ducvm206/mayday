package com.ducvm.mayday.controller;

import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/templates")
public class TemplateController extends BaseController {
	private final TemplateService service;
	private final JwtService jwt;
	private final AccountRepository accounts;

	@PostMapping
	public ResponseEntity<?> create(@RequestHeader(value="Authorization",required=false) String auth,
			@RequestBody(required=false) Map<String,Object> body){
		try{String token=token(auth);Account actor=account(token);admin(token);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Template created",service.create(body,actor.getPersonId()));}
		catch(ApiException e){return handleApiException(e);}
	}
	@GetMapping("/all")
	public ResponseEntity<?> list(@RequestHeader(value="Authorization",required=false) String auth,
			@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int limit){
		try{token(auth);Map<String,Object> result=service.list(page,limit);return ResponseEntity.ok(Map.of("code","1000","message","OK","data",result.get("items"),"total",result.get("total")));}
		catch(ApiException e){return handleApiException(e);}
	}
	@GetMapping("/{code}")
	public ResponseEntity<?> detail(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code){
		try{token(auth);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"OK",service.detail(code));}
		catch(ApiException e){return handleApiException(e);}
	}
	@PutMapping("/{code}")
	public ResponseEntity<?> update(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code,@RequestBody(required=false) Map<String,Object> body){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Template updated",service.updateTemplate(code,body));}
		catch(ApiException e){return handleApiException(e);}
	}
	@PostMapping("/{code}/publish")
	public ResponseEntity<?> publish(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code,@RequestParam(defaultValue="true") boolean active){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Template status updated",service.setPublished(code,active));}
		catch(ApiException e){return handleApiException(e);}
	}
	@DeleteMapping("/{code}")
	public ResponseEntity<?> delete(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code){
		try{String t=token(auth);admin(t);service.deleteTemplate(code);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Template deleted",Map.of());}
		catch(ApiException e){return handleApiException(e);}
	}
	@PostMapping("/{code}/sections")
	public ResponseEntity<?> createSection(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code,@RequestBody(required=false) Map<String,Object> body){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Section created",service.createSection(code,body));}
		catch(ApiException e){return handleApiException(e);}
	}
	@PutMapping("/sections/{id}")
	public ResponseEntity<?> updateSection(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable Long id,@RequestBody(required=false) Map<String,Object> body){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Section updated",service.updateSection(id,body));}
		catch(ApiException e){return handleApiException(e);}
	}
	@DeleteMapping("/sections/{id}")
	public ResponseEntity<?> deleteSection(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable Long id){
		try{String t=token(auth);admin(t);service.deleteSection(id);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Section deleted",Map.of());}
		catch(ApiException e){return handleApiException(e);}
	}
	@PostMapping("/sections/{id}/questions")
	public ResponseEntity<?> createQuestion(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable Long id,@RequestBody(required=false) Map<String,Object> body){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Question created",service.createQuestion(id,body));}
		catch(ApiException e){return handleApiException(e);}
	}
	@PutMapping("/questions/{code}")
	public ResponseEntity<?> updateQuestion(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code,@RequestBody(required=false) Map<String,Object> body){
		try{String t=token(auth);admin(t);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Question updated",service.updateQuestion(code,body));}
		catch(ApiException e){return handleApiException(e);}
	}
	@DeleteMapping("/questions/{code}")
	public ResponseEntity<?> deleteQuestion(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String code){
		try{String t=token(auth);admin(t);service.deleteQuestion(code);return respond(HttpStatus.OK,ResponseCode.SUCCESS,"Question deleted",Map.of());}
		catch(ApiException e){return handleApiException(e);}
	}
	private String token(String auth){if(auth==null||!auth.startsWith("Bearer ")||auth.length()<=7)throw new ApiException(ResponseCode.TOKEN_INVALID);String t=auth.substring(7);try{jwt.extractUsername(t);}catch(Exception e){throw new ApiException(ResponseCode.TOKEN_INVALID);}return t;}
	private Account account(String token){String username=jwt.extractUsername(token);return accounts.findByUsername(username).orElseThrow(()->new ApiException(ResponseCode.OBJECT_NOT_EXISTED));}
	private void admin(String token){Long role=jwt.extractRoleId(token);if(!Objects.equals(role,(long)Roles.ADMIN.getId()))throw new ApiException(ResponseCode.NOT_ACCESS);}
}
