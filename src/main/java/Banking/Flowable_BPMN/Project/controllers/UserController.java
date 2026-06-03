package Banking.Flowable_BPMN.Project.controllers;

import Banking.Flowable_BPMN.Project.Dto.MeDto;
import Banking.Flowable_BPMN.Project.Dto.UpdateMeRequest;
import Banking.Flowable_BPMN.Project.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<MeDto> getMe() {
        return ResponseEntity.ok(userService.getCurrentUser());
    }

    @PatchMapping("/me")
    public ResponseEntity<String> updateMe(@RequestBody UpdateMeRequest request) {
        userService.updateCurrentUser(request);
        return ResponseEntity.ok("Profile updated successfully");
    }


}