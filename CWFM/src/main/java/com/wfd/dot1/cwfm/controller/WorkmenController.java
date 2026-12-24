package com.wfd.dot1.cwfm.controller;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wfd.dot1.cwfm.dao.WorkmenDao;
import com.wfd.dot1.cwfm.dto.AadharCheckDto;
import com.wfd.dot1.cwfm.dto.ApproveRejectGatePassDto;
import com.wfd.dot1.cwfm.dto.ApproverStatusDTO;
import com.wfd.dot1.cwfm.dto.GatePassActionDto;
import com.wfd.dot1.cwfm.dto.GatePassListingDto;
import com.wfd.dot1.cwfm.dto.RequestPayload;
import com.wfd.dot1.cwfm.enums.GatePassStatus;
import com.wfd.dot1.cwfm.enums.GatePassType;
import com.wfd.dot1.cwfm.enums.UserRole;
import com.wfd.dot1.cwfm.pojo.CMSRoleRights;
import com.wfd.dot1.cwfm.pojo.CmsContractorWC;
import com.wfd.dot1.cwfm.pojo.CmsGeneralMaster;
import com.wfd.dot1.cwfm.pojo.Contractor;
import com.wfd.dot1.cwfm.pojo.DeptMapping;
import com.wfd.dot1.cwfm.pojo.GatePassMain;
import com.wfd.dot1.cwfm.pojo.MasterUser;
import com.wfd.dot1.cwfm.pojo.PersonOrgLevel;
import com.wfd.dot1.cwfm.pojo.PrincipalEmployer;
import com.wfd.dot1.cwfm.pojo.Trade;
import com.wfd.dot1.cwfm.pojo.Workorder;
import com.wfd.dot1.cwfm.pojo.Zone;
import com.wfd.dot1.cwfm.service.CommonService;
import com.wfd.dot1.cwfm.service.PrincipalEmployerService;
import com.wfd.dot1.cwfm.service.WorkmenService;
import com.wfd.dot1.cwfm.util.QueryFileWatcher;
import com.wfd.dot1.cwfm.util.VerhoeffAlgorithm;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/contractworkmen")
public class WorkmenController {

	private static final Logger log = LoggerFactory.getLogger(WorkmenController.class.getName());
	// commit trial
	@Autowired
	WorkmenService workmenService;

	@Autowired
	CommonService commonService;

	@Autowired
	PrincipalEmployerService peService;

	@Autowired
	WorkmenDao workmenDao;

	@Autowired
	VerhoeffAlgorithm verhoeff;

	@GetMapping("/addQuickOB")
	public String createGatePass(HttpServletRequest request, HttpServletResponse response) {

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into addQuickOBForm" + user.getUserId());

		String transactionId = workmenService.generateTransactionId();
		request.setAttribute("transactionId", transactionId);
		// workmenService.createDraftGatepass(transactionId,String.valueOf(user.getUserId()));
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);
		// Eic
		// List<MasterUser> eicList =
		// workmenService.getAllEicManager(user.getUserAccount());
		// request.setAttribute("EIC", eicList);
		// Get All GeneralMaster
		List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout",
				// "ZONE", "Zone",
				"WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});

		return "contractWorkmen/quickOBAdd";
	}

	@GetMapping("/getAllEic")
	public ResponseEntity<List<MasterUser>> getAllEic(@RequestParam("unitId") String unitId,
			@RequestParam("deptId") String deptId) {
		log.info("Fetching contractors for unitId: " + unitId + " and userId: " + deptId);
		try {
			List<MasterUser> eicList = workmenService.getAllEicManager(unitId, deptId);
			if (eicList.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(eicList, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching contractors: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/getAllContractors")
	public ResponseEntity<List<Contractor>> getAllContractors(@RequestParam("unitId") String unitId,
			@RequestParam("userAccount") String userAccount, HttpServletRequest request, HttpServletResponse response) {
		log.info("Fetching contractors for unitId: " + unitId + " and userId: " + userAccount);
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			List<Contractor> contractors = new ArrayList<Contractor>();
			if (user != null) {
				if ("System Admin".equals(user.getRoleName())) {
					contractors = workmenService.getAllContractorForAdmin(unitId);
				} else {
					contractors = workmenService.getAllContractorBasedOnPE(unitId, userAccount);
				}
			}
			// List<Contractor> contractors =
			// workmenService.getAllContractorBasedOnPE(unitId, userAccount);
			if (contractors.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(contractors, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching contractors: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/getAllWorkOrders")
	public ResponseEntity<List<Workorder>> getAllWorkorders(@RequestParam("unitId") String unitId,
			@RequestParam("contractorId") String contractorId) {
		log.info("Entering into getAllWorkorders for: " + unitId + " and contractorId: " + contractorId);
		try {
			List<Workorder> workorders = workmenService.getAllWorkordersBasedOnPEAndContractor(unitId, contractorId);
			if (workorders.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(workorders, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching workorders: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	@GetMapping("/getAllWC")
	public ResponseEntity<List<CmsContractorWC>> getAllWC(@RequestParam("unitId") String unitId,
			@RequestParam("contractorId") String contractorId, @RequestParam("workorderId") String workorderId) {
		log.info("Entering into getAllWCs for: " + unitId + " contractorId: " + contractorId + " and workorderId: "
				+ workorderId);
		try {
			List<CmsContractorWC> wcs = workmenService.getAllWCBasedOnPEAndCont(unitId, contractorId, workorderId);
			if (wcs.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(wcs, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching getAllWCs: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	@GetMapping("/getAllSkills")
	public ResponseEntity<List<DeptMapping>> getAllSkills(@RequestParam("unitId") String unitId,
			@RequestParam("tradeId") String tradeId) {
		log.info("Entering into getAllSkills for: " + unitId + " tradeId: " + tradeId);
		try {
			List<DeptMapping> skills = workmenService.getAllSkills(unitId, tradeId);
			if (skills.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(skills, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching getAllSkills: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	@GetMapping("/getAllTrades")
	public ResponseEntity<Set<Trade>> getAllTrades(@RequestParam("unitId") String unitId) {
		log.info("Entered into getAllTrades for unitId:" + unitId);
		try {
			List<Trade> trades = workmenService.getAllTradesBasedOnPE(unitId);
			if (trades.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			Set<Trade> tradeSet = trades.stream()
					.sorted(Comparator.comparing(Trade::getTradeName, String.CASE_INSENSITIVE_ORDER))
					.collect(Collectors.toCollection(LinkedHashSet::new));
			return new ResponseEntity<>(tradeSet, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching trades: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	@GetMapping("/getAllDepartments")
	public ResponseEntity<Set<DeptMapping>> getAllDepartments(HttpServletRequest request, HttpServletResponse response,
			@RequestParam("unitId") String unitId) {
		log.info("Entered into getAllDepartments for unitId:" + unitId);
		try {

			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> dept = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
			List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area", new ArrayList<>());

			List<DeptMapping> departments = workmenService.getAllDepartmentsOnPE(unitId);

			List<DeptMapping> loggedDept = new ArrayList<>();
			for (PersonOrgLevel p : dept) {
				DeptMapping d = new DeptMapping();
				d.setDepartment(p.getDescription());
				d.setDepartmentId(Integer.parseInt(p.getId()));
				loggedDept.add(d);
			}

			// Build Set<String> of logged dept IDs
			Set<String> loggedDeptIds = dept.stream().map(PersonOrgLevel::getId) // keep as String
					.collect(Collectors.toSet());

			// Filter departments
			Set<DeptMapping> depSet = departments.stream()
					.filter(d -> loggedDeptIds.contains(String.valueOf(d.getDepartmentId())))
					.collect(Collectors.toCollection(LinkedHashSet::new));

			if (depSet.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(depSet, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching Departments: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	@GetMapping("/getAllSubDepartments")
	public ResponseEntity<Set<DeptMapping>> getAllSubDepartments(HttpServletRequest request,
			HttpServletResponse response, @RequestParam("unitId") String unitId,
			@RequestParam("departmentId") String departmentId) {
		log.info("Entering into getAllSubDepartments for: " + unitId + " departmentId: " + departmentId);
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> dept = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
			List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area", new ArrayList<>());

			List<DeptMapping> loggedDept = new ArrayList<>();
			for (PersonOrgLevel p : subdepartments) {
				DeptMapping d = new DeptMapping();
				d.setDepartment(p.getDescription());
				d.setDepartmentId(Integer.parseInt(p.getId()));
				loggedDept.add(d);
			}
			List<DeptMapping> Subdept = workmenService.getAllSubDepartments(unitId, departmentId);

			// Build Set<String> of logged dept IDs
			Set<String> loggedDeptIds = subdepartments.stream().map(PersonOrgLevel::getId) // keep as String
					.collect(Collectors.toSet());

			// Filter departments
			Set<DeptMapping> depSet = Subdept.stream()
					.filter(d -> loggedDeptIds.contains(String.valueOf(d.getSubDepartmentId())))
					.collect(Collectors.toSet());

			if (depSet.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(depSet, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching SubDepartments: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	private static final String ROOT_DIRECTORY = "D:/wfd_cwfm/ep_docs/";

//    public String uploadFullTimeContractorDocuments( MultipartFile aadharFile,
//                                         MultipartFile policeFile,
//                                         MultipartFile profilePic,
//                                         MultipartFile appointmentFile,
//                                         String userId,
//                                         String gatePassId) {
//
//        // Create directory path
//        String directoryPath = ROOT_DIRECTORY + userId + "/"+gatePassId+"/";
//        
//        try {
//            // Ensure the directory exists, if not create it
//            Path path = Paths.get(directoryPath);
//            if (!Files.exists(path)) {
//                Files.createDirectories(path);
//            }
//
//            // Save Aadhar PDF
//            if (!aadharFile.isEmpty()) {
//            	  String ext = getExtension(aadharFile);
//                String aadharFilePath = directoryPath + "aadhar"+ext;
//                saveFile(aadharFile, aadharFilePath);
//            }
//
//            // Save Police Verification PDF
//            if (!policeFile.isEmpty()) {
//            	String ext = getExtension(policeFile);
//                String policeFilePath = directoryPath + "police"+ext;
//                saveFile(policeFile, policeFilePath);
//            }
//            
//            // Save Profile Pic
//            if(!profilePic.isEmpty()) {
//            	String profilePicPath = directoryPath +profilePic.getOriginalFilename();
//            	saveFile(profilePic,profilePicPath);
//            }
//            //Save appointment PDF
//            if (!appointmentFile.isEmpty()) {
//            	String ext = getExtension(appointmentFile);
//                String appointmentFilePath = directoryPath + "appointment"+ext;
//                saveFile(appointmentFile, appointmentFilePath);
//            }
//
//            // Return success message
//            return "success";
//
//        } catch (IOException e) {
//            e.printStackTrace();
//            return "failed";
//        }
//    }
	public String uploadFullTimeContractorDocuments(MultipartFile aadharFile, MultipartFile policeFile,
			MultipartFile profilePic, MultipartFile appointmentFile, String userId, String gatePassId) {

		// Create directory path
		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Create directory only if at least one file is provided
			boolean hasFile = (aadharFile != null && !aadharFile.isEmpty())
					|| (policeFile != null && !policeFile.isEmpty()) || (profilePic != null && !profilePic.isEmpty())
					|| (appointmentFile != null && !appointmentFile.isEmpty());

			// If no files are uploaded, skip document saving.
			if (!hasFile) {
				return "success";
			}

			// Ensure the directory exists
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			// Save Aadhaar file if provided
			if (aadharFile != null && !aadharFile.isEmpty()) {
				String ext = getExtension(aadharFile);
				String aadharFilePath = directoryPath + "aadhar" + ext;
				saveFile(aadharFile, aadharFilePath);
			}

			// Save Police Verification file if provided
			if (policeFile != null && !policeFile.isEmpty()) {
				String ext = getExtension(policeFile);
				String policeFilePath = directoryPath + "police" + ext;
				saveFile(policeFile, policeFilePath);
			}

			// Save Profile Picture if provided
			if (profilePic != null && !profilePic.isEmpty()) {
				String originalFilename = Paths
						.get(profilePic.getOriginalFilename() != null ? profilePic.getOriginalFilename() : "profile")
						.getFileName().toString();

				String profilePicPath = directoryPath + originalFilename;
				saveFile(profilePic, profilePicPath);
			}

			// Save Appointment file if provided
			if (appointmentFile != null && !appointmentFile.isEmpty()) {
				String ext = getExtension(appointmentFile);
				String appointmentFilePath = directoryPath + "appointment" + ext;
				saveFile(appointmentFile, appointmentFilePath);
			}

			return "success";

		} catch (IOException e) {
			e.printStackTrace();
			return "failed";
		}
	}

	public String uploadDocuments(MultipartFile aadharFile, MultipartFile policeFile, MultipartFile profilePic,
			MultipartFile appointmentFile, String userId, String gatePassId) {

		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

// ✅ AADHAR
			if (aadharFile != null && !aadharFile.isEmpty()) {
				deleteExistingFile(directoryPath, "aadhar"); // 🔥 KEY FIX
				String ext = getExtension(aadharFile);
				saveFile(aadharFile, directoryPath + "aadhar" + ext);
			}

// ✅ POLICE
			if (policeFile != null && !policeFile.isEmpty()) {
				deleteExistingFile(directoryPath, "police");
				String ext = getExtension(policeFile);
				saveFile(policeFile, directoryPath + "police" + ext);
			}

// ✅ PROFILE PIC
//if (profilePic != null && !profilePic.isEmpty()) {
//deleteExistingFile(directoryPath, "profile");
//String ext = getExtension(profilePic);
//saveFile(profilePic, directoryPath + "profile" + ext);
//}

			if (profilePic != null && !profilePic.isEmpty()) {
				String profilePicPath = directoryPath + profilePic.getOriginalFilename();
				saveFile(profilePic, profilePicPath);
			}

// ✅ APPOINTMENT
			if (appointmentFile != null && !appointmentFile.isEmpty()) {
				deleteExistingFile(directoryPath, "appointment");
				String ext = getExtension(appointmentFile);
				saveFile(appointmentFile, directoryPath + "appointment" + ext);
			}

			return "success";

		} catch (IOException e) {
			e.printStackTrace();
			return "failed";
		}
	}

	// Utility method to save file
	private void saveFile(MultipartFile file, String path) throws IOException {
		byte[] bytes = file.getBytes();
		Path filePath = Paths.get(path);
		Files.write(filePath, bytes);
	}

	private String getExtension(MultipartFile file) {
		String originalFileName = file.getOriginalFilename();
		if (originalFileName != null && originalFileName.contains(".")) {
			return originalFileName.substring(originalFileName.lastIndexOf("."));
		}
		return "";
	}

	@PostMapping("/saveGatePass")
	@ResponseBody
	public ResponseEntity<String> saveGatePass(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "aadharFile", required = false) MultipartFile aadharFile,
			@RequestParam(value = "policeFile", required = false) MultipartFile policeFile,
			@RequestParam(value = "profilePic", required = false) MultipartFile profilePic,
			@RequestParam(value = "appointmentFile", required = false) MultipartFile appointmentFile,
			@RequestParam(value = "additionalFiles", required = false) List<MultipartFile> additionalFiles,
			@RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
			@RequestParam("remainingDocTypes") String remainingDocTypesJson, HttpServletRequest request,
			HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		String transactionId = null;
		GatePassMain gatePassMain;

		try {
			// Convert the JSON string back to the GatePassMain object
			ObjectMapper objectMapper = new ObjectMapper();
			gatePassMain = objectMapper.readValue(jsonData, GatePassMain.class);
			List<String> remainingDocTypes = objectMapper.readValue(remainingDocTypesJson, List.class);
			GatePassMain existing = workmenService
					.getIndividualContractWorkmenDraftDetails(gatePassMain.getTransactionId());
			// Log the received GatePassMain object
			log.info("Received GatePassMain: {}", gatePassMain);

			gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));
			gatePassMain.setAadharDocName((aadharFile != null && !aadharFile.isEmpty()) ? "aadhar"
					: existing != null ? existing.getAadharDocName() : "");

			gatePassMain.setPoliceVerificationDocName((policeFile != null && !policeFile.isEmpty()) ? "police"
					: existing != null ? existing.getPoliceVerificationDocName() : "");

			gatePassMain.setAppointmentDocName((appointmentFile != null && !appointmentFile.isEmpty()) ? "appointment"
					: existing != null ? existing.getAppointmentDocName() : "");

			// ✅ PROFILE (ORIGINAL FILENAME)
			if (profilePic != null && !profilePic.isEmpty()) {
				gatePassMain.setPhotoName(profilePic.getOriginalFilename());
			} else if (existing != null) {
				gatePassMain.setPhotoName(existing.getPhotoName());
			} else {
				gatePassMain.setPhotoName("");
			}
			// Mapping document types to their corresponding setter methods
			Map<String, Consumer<String>> docTypeSetterMap = new HashMap<>();
			docTypeSetterMap.put("Bank", gatePassMain::setBankDocName);
			docTypeSetterMap.put("Id2", gatePassMain::setIdProof2DocName);
			docTypeSetterMap.put("Other", gatePassMain::setOtherDocName);
			docTypeSetterMap.put("Medical", gatePassMain::setMedicalDocName);
			docTypeSetterMap.put("Education", gatePassMain::setEducationDocName);
			docTypeSetterMap.put("Training", gatePassMain::setTrainingDocName);
			docTypeSetterMap.put("Form11", gatePassMain::setForm11DocName);
			Map<String, Consumer<String>> setterMap = new HashMap<>();
			setterMap.put("bank", gatePassMain::setBankDocName);
			setterMap.put("id2", gatePassMain::setIdProof2DocName);
			setterMap.put("other", gatePassMain::setOtherDocName);
			setterMap.put("medical", gatePassMain::setMedicalDocName);
			setterMap.put("education", gatePassMain::setEducationDocName);
			setterMap.put("training", gatePassMain::setTrainingDocName);
			setterMap.put("form11", gatePassMain::setForm11DocName);

			// ✅ STEP 3: Existing values map
			Map<String, String> existingMap = new HashMap<>();
			if (existing != null) {
				existingMap.put("bank", existing.getBankDocName());
				existingMap.put("id2", existing.getIdProof2DocName());
				existingMap.put("other", existing.getOtherDocName());
				existingMap.put("medical", existing.getMedicalDocName());
				existingMap.put("education", existing.getEducationDocName());
				existingMap.put("training", existing.getTrainingDocName());
				existingMap.put("form11", existing.getForm11DocName());
			}

			// ✅ STEP 4: Track newly uploaded
			Set<String> uploadedNow = new HashSet<>();

			if (additionalFiles != null && documentTypes != null) {
				for (int i = 0; i < additionalFiles.size(); i++) {
					MultipartFile file = additionalFiles.get(i);
					String docType = documentTypes.get(i).toLowerCase();

					if (file != null && !file.isEmpty()) {
						setterMap.get(docType).accept(docType);
						uploadedNow.add(docType);
					}
				}
			}

			// ✅ STEP 5: Final decision (MOST IMPORTANT)
			for (String docType : setterMap.keySet()) {

				if (uploadedNow.contains(docType)) {
					// ✅ Already handled
					continue;
				}

				if (remainingDocTypes.contains(docType)) {
					// ✅ Keep existing
					setterMap.get(docType).accept(existingMap.get(docType));
				} else {
					// ❌ Removed → clear DB
					setterMap.get(docType).accept(null);
				}
			}

			// DETERMINE ISMW FROM ADDRESS PINCODE AND PE STATE
			String address = gatePassMain.getAddress();
			String unitId = gatePassMain.getUnitId();
			String ismw = workmenService.determineISMW(address, unitId);
			gatePassMain.setIsmw(ismw);
			log.info("ISMW calculated successfully. UnitId={}, Address={}, ISMW={}", unitId, address, ismw);

			if ("project".equals(gatePassMain.getOnboardingType())) {
				transactionId = workmenService.saveProjectGatePass(gatePassMain);
			} else {
				transactionId = workmenService.saveGatePass(gatePassMain);
			}

			if (transactionId != null) {
				if (transactionId.contains("mandatory") || transactionId.contains("exceeded")
						|| transactionId.contains("Blocked") || transactionId.contains("Migrant")) {
					// if user wants we can draft the record
					// workmenService.draftGatePass(gatePassMain);
					return new ResponseEntity<>(transactionId, HttpStatus.BAD_REQUEST);
					// Map<String, String> errorResponse = new HashMap<>();
					// errorResponse.put("status", "error");
					// errorResponse.put("message", transactionId);

					// return ResponseEntity
					// .status(HttpStatus.BAD_REQUEST)
					// .body(new ObjectMapper().writeValueAsString(errorResponse));
				} else {
					if ((aadharFile != null && !aadharFile.isEmpty()) || (policeFile != null && !policeFile.isEmpty())
							|| (appointmentFile != null && !appointmentFile.isEmpty())
							|| (profilePic != null && !profilePic.isEmpty())) {
						uploadDocuments(aadharFile, policeFile, profilePic, appointmentFile,
								String.valueOf(user.getUserId()), transactionId);
					}
					// Upload additional files
					// if (additionalFiles != null && documentTypes != null) {
					uploadDraftAdditionalDocuments(additionalFiles, documentTypes, remainingDocTypes,
							String.valueOf(user.getUserId()), transactionId, existing);
					// }
					return new ResponseEntity<>("contractWorkmen/list", HttpStatus.OK);
				}
			}
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);

		} catch (Exception e) {
			log.error("Error saving data: ", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@GetMapping("/list")
	public String getAllPrincipalEmployer(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		List<PersonOrgLevel> businessType = groupedByLevelDef.getOrDefault("Business Type", new ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/list");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		request.setAttribute("BusinessType", businessType);

		return "contractWorkmen/approverList";
	}

	@PostMapping("/quickOBList")
	public ResponseEntity<List<GatePassListingDto>> gatePassListingDetails(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId,
			@RequestParam(value = "businessType", required = false) String businessType,
			@RequestParam(value = "type", required = false) String type, HttpServletRequest request,
			HttpServletResponse response) {

		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				if ("project".equals(type)) {
					listDto = workmenService.getGatePassListingDetails(principalEmployerId, deptId,
							String.valueOf(user.getUserId()), GatePassType.PROJECT.getStatus(), type, contList);
				} else {
					listDto = workmenService.getGatePassListingDetails(principalEmployerId, deptId,
							String.valueOf(user.getUserId()), GatePassType.CREATE.getStatus(), type, contList);
				}
			} else {
				if ("project".equals(type)) {
					listDto = workmenService.getGatePassListingForApprovers(principalEmployerId, deptId, user,
							GatePassType.PROJECT.getStatus(), type);
				} else {
					listDto = workmenService.getGatePassListingForApprovers(principalEmployerId, deptId, user,
							GatePassType.CREATE.getStatus(), type);
				}
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/getWorkmenDetailBasedOnId")
	public ResponseEntity<List<GatePassListingDto>> getWorkmenDetailBasedOnId(
			@RequestParam(value = "gatePassId", required = false) String gatePassId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

			// Sample data (replace with your database queries)
			List<GatePassListingDto> listDto = workmenService.getWorkmenDetailBasedOnId(gatePassId);

			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/view/{transactionId}")
	public String viewIndividualContractWorkmenDetails(@PathVariable("transactionId") String transactionId,
			HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + transactionId);
		GatePassMain gatePassMainObj = null;
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetails(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + transactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("ONBOARDINGDOCTYPE".equals(gmType)) {
					gatePassMainObj.setOnboardingDocType(generalMaster.getGmName());
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("ONBOARDINGDOCTYPE", "onboardingDocType");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});
			// display the training type and name while approving for eic,security
			List<ApproveRejectGatePassDto> trainingList = workmenService.getTrainingDetails(gatePassMainObj.getUnitId(),
					gatePassMainObj.getDepartment());
			request.setAttribute("trainingList", trainingList);

			// EXISTING TRAINING RECORDS
			List<ApproveRejectGatePassDto> existingTrainingRecords = workmenService
					.getExistingTrainingRecords(gatePassMainObj.getTransactionId());
			request.setAttribute("existingTrainingRecords", existingTrainingRecords);

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();

			if (gatePassMainObj.getOnboardingType().equals("project")) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.PROJECT.getStatus(), gatePassMainObj.getComments());

			} else {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.CREATE.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);
		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + transactionId);
		if (gatePassMainObj.getOnboardingType().equals("regular"))
			return "contractWorkmen/view";
		else if (gatePassMainObj.getOnboardingType().equals("quick"))
			return "contractWorkmen/quickOnboardingView";
		else
			return "contractWorkmen/projectOnboardingView";
	}

	@PostMapping("/approveRejectGatePass")
	public ResponseEntity<String> approveRejectGatePass(@RequestBody ApproveRejectGatePassDto dto,
			HttpServletRequest request, HttpServletResponse response) {
		String result = null;
		try {
			ObjectMapper objectMapper = new ObjectMapper();
			String approveRejectGatePass = objectMapper.writeValueAsString(dto);
			log.info("Received approveRejectGatePass JSON: {}", approveRejectGatePass);
		} catch (Exception e) {
			log.error("Error converting approveRejectGatePass to JSON", e);
		}
		try {
			result = workmenService.approveRejectGatePass(dto);
			if (null != result) {
				if (result.contains("mandatory") || result.contains("exceeded") || result.contains("Blocked")) {
					return new ResponseEntity<>(result, HttpStatus.BAD_REQUEST);
				}
				return new ResponseEntity<>(result, HttpStatus.OK);
			}
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@GetMapping("/viewFile/{encodedData}")
	public void viewFile(@PathVariable("encodedData") String encodedData, HttpServletResponse response) {
		try {
			String decodedJson = new String(Base64.getDecoder().decode(encodedData), StandardCharsets.UTF_8);

			ObjectMapper mapper = new ObjectMapper();
			Map<String, String> data = mapper.readValue(decodedJson, new TypeReference<>() {
			});
			String transactionId = data.get("transactionId");
			String userId = data.get("userId");
			String docType = data.get("docType"); // can be docType OR filename

			String folderPath = ROOT_DIRECTORY + userId + "/" + transactionId + "/";
			File folder = new File(folderPath);

			if (!folder.exists()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "Folder not found");
				return;
			}

			File file = null;

			// ✅ CASE 1: If docType contains extension → it's profile pic filename
			if (docType.contains(".")) {
				file = new File(folderPath + docType);
			} else {
				// ✅ CASE 2: Normal documents → find by docType.*
				for (File f : folder.listFiles()) {
					if (f.getName().toLowerCase().startsWith(docType.toLowerCase() + ".")) {
						file = f;
						break;
					}
				}
			}

			if (file == null || !file.exists()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found: " + docType);
				return;
			}

			// Detect content type
			String contentType = Files.probeContentType(file.toPath());
			if (contentType == null)
				contentType = "application/octet-stream";

			response.setContentType(contentType);
			response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");

			Files.copy(file.toPath(), response.getOutputStream());
			response.getOutputStream().flush();

		} catch (Exception e) {
			e.printStackTrace();
			try {
				response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error opening file");
			} catch (IOException ignored) {
			}
		}
	}

	private String uploadFullTimeContractorAdditionalDocuments(List<MultipartFile> additionalFiles,
			List<String> documentTypes, String userId, String gatePassId) {
		// Create directory path
		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Ensure the directory exists, if not create it
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			for (int i = 0; i < additionalFiles.size(); i++) {
				MultipartFile file = additionalFiles.get(i);
				String docType = documentTypes.get(i);
				docType = docType.toLowerCase();
				String originalFileName = file.getOriginalFilename();

				// ✅ Extract extension (.pdf, .jpg, .png)
				String extension = "";
				if (originalFileName != null && originalFileName.contains(".")) {
					extension = originalFileName.substring(originalFileName.lastIndexOf("."));
				}

				// ✅ Create new file name
				String fileName = docType + extension;
				String filePath = directoryPath + fileName;

				// Save the file
				if (!file.isEmpty()) {
					saveFile(file, filePath);
				}
			}

			return "success";

		} catch (IOException e) {
			log.error("Failed to save additional documents: ", e);
			return "failed";
		}
	}

	private String uploadAdditionalDocuments(List<MultipartFile> additionalFiles, List<String> documentTypes,
			String userId, String gatePassId) {

		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			for (int i = 0; i < additionalFiles.size(); i++) {

				MultipartFile file = additionalFiles.get(i);
				String docType = documentTypes.get(i);

				if (file == null || file.isEmpty() || docType == null || docType.trim().isEmpty()) {
					continue; // skip invalid entries
				}

				docType = docType.toLowerCase().trim();

// ✅ DELETE OLD FILE (CRITICAL FIX)
				deleteExistingFile(directoryPath, docType);

// ✅ Extract extension
				String originalFileName = file.getOriginalFilename();
				String extension = "";

				if (originalFileName != null && originalFileName.contains(".")) {
					extension = originalFileName.substring(originalFileName.lastIndexOf("."));
				}

// ✅ Save with fixed name
				String fileName = docType + extension;
				String filePath = directoryPath + fileName;

				saveFile(file, filePath);
			}

			return "success";

		} catch (IOException e) {
			log.error("Failed to save additional documents: ", e);
			return "failed";
		}
	}

	private String uploadDraftAdditionalDocuments(List<MultipartFile> additionalFiles, List<String> documentTypes,
			List<String> remainingDocTypes, String userId, String gatePassId, GatePassMain existingRecord) {

		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			File folder = new File(directoryPath);

			if (!folder.exists()) {
				folder.mkdirs();
			}

			// ✅ STEP 1: Normalize UI doc types
			Set<String> uiDocs = new HashSet<>();
			if (remainingDocTypes != null) {
				uiDocs = remainingDocTypes.stream().filter(Objects::nonNull).map(s -> s.trim().toLowerCase())
						.collect(Collectors.toSet());
			}

			// ✅ STEP 2: Track uploaded now
			Set<String> uploadedNow = new HashSet<>();
			if (additionalFiles != null && documentTypes != null) {
				for (int i = 0; i < additionalFiles.size(); i++) {
					MultipartFile file = additionalFiles.get(i);
					String docType = documentTypes.get(i);

					if (file != null && !file.isEmpty() && docType != null) {
						uploadedNow.add(docType.toLowerCase().trim());
					}
				}
			}

			// ✅ STEP 3: Profile filename (SAFE)
			String profileFileName = (existingRecord != null && existingRecord.getPhotoName() != null)
					? existingRecord.getPhotoName().trim()
					: null;

			// ✅ STEP 4: Allowed additional doc types
			Set<String> validDocTypes = new HashSet<>(
					Arrays.asList("bank", "id2", "other", "medical", "education", "training", "form11"));

			// ==========================================
			// ✅ STEP 5: DELETE LOGIC (SAFE)
			// ==========================================
			File[] files = folder.listFiles();

			if (files != null) {
				for (File file : files) {

					String fileName = file.getName();
					String lowerName = fileName.toLowerCase().trim();

					// 🚫 Skip main docs
					if (lowerName.startsWith("aadhar") || lowerName.startsWith("police")
							|| lowerName.startsWith("appointment")) {
						continue;
					}

					// 🚫 Skip profile (VERY IMPORTANT)
					if (profileFileName != null && fileName.equalsIgnoreCase(profileFileName)) {
						continue;
					}

					// Extract docType
					int dotIndex = lowerName.lastIndexOf(".");
					if (dotIndex == -1)
						continue;

					String docType = lowerName.substring(0, dotIndex).trim();

					// 🚫 Skip unknown files (protect profile & others)
					if (!validDocTypes.contains(docType)) {
						continue;
					}

					// ❌ Case 1: Removed in UI → DELETE
					if (!uiDocs.contains(docType)) {
						file.delete();
						continue;
					}

					// 🔁 Case 2: Re-upload → DELETE old first
					if (uploadedNow.contains(docType)) {
						file.delete();
					}
				}
			}

			// ==========================================
			// ✅ STEP 6: SAVE NEW FILES
			// ==========================================
			if (additionalFiles != null && documentTypes != null) {

				for (int i = 0; i < additionalFiles.size(); i++) {

					MultipartFile file = additionalFiles.get(i);
					String docType = documentTypes.get(i);

					if (file != null && !file.isEmpty() && docType != null) {

						String normalizedDocType = docType.toLowerCase().trim();

						String extension = getExtension(file);

						Path filePath = Paths.get(directoryPath + normalizedDocType + extension);

						Files.write(filePath, file.getBytes());
					}
				}
			}

			return "success";

		} catch (Exception e) {
			e.printStackTrace();
			return "failed";
		}
	}

	@PostMapping("/lostDamagegatePassAction")
	public ResponseEntity<String> lostgatePassAction(@RequestBody GatePassActionDto dto, HttpServletRequest request,
			HttpServletResponse response) {
		String result = null;
		try {
			ObjectMapper objectMapper = new ObjectMapper();
			String gatePassActionDto = objectMapper.writeValueAsString(dto);
			log.info("Received gatePassActionDto JSON: {}", gatePassActionDto);
		} catch (Exception e) {
			log.error("Error converting gatePassActionDto to JSON", e);
		}
		try {
			result = workmenService.gatePassAction(dto);
			if (null != result) {

				if (dto.getGatePassType().equals(GatePassType.CREATE.getStatus())) {
					result = "contractWorkmen/view";
				} else if (dto.getGatePassType().equals(GatePassType.CANCEL.getStatus())) {
					result = "contractWorkmen/cancelView";
				} else if (dto.getGatePassType().equals(GatePassType.BLOCK.getStatus())) {
					result = "contractWorkmen/blockView";
				} else if (dto.getGatePassType().equals(GatePassType.UNBLOCK.getStatus())) {
					result = "contractWorkmen/unblockView";
				} else if (dto.getGatePassType().equals(GatePassType.BLACKLIST.getStatus())) {
					result = "contractWorkmen/blackView";
				} else if (dto.getGatePassType().equals(GatePassType.DEBLACKLIST.getStatus())) {
					result = "contractWorkmen/deblackView";
				} else if (dto.getGatePassType().equals(GatePassType.LOSTORDAMAGE.getStatus())) {
					result = "contractWorkmen/lostView";
				} else if (dto.getGatePassType().equals(GatePassType.RENEW.getStatus())) {
					result = "contractWorkmen/renewView";
				}
				return new ResponseEntity<>(result, HttpStatus.OK);
			}
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@PostMapping("/cancelGatePassAction")
	public ResponseEntity<String> cancelGatePassAction(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "exitFile", required = false) MultipartFile exitFile,
			@RequestParam(value = "fnfFile", required = false) MultipartFile fnfFile,
			@RequestParam(value = "feedbackFile", required = false) MultipartFile feedbackFile,
			@RequestParam(value = "rateManagerFile", required = false) MultipartFile rateManagerFile,
			@RequestParam(value = "locFile", required = false) MultipartFile locFile, HttpServletRequest request,
			HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		String result = null;
		GatePassActionDto dto = null;
		GatePassMain gatePassMain = null;

		try {
			ObjectMapper mapper = new ObjectMapper();

			// Parse JSON into DTO (for workflow)
			dto = mapper.readValue(jsonData, GatePassActionDto.class);

			// Parse JSON into GatePassMain (for DB entity)
			gatePassMain = mapper.readValue(jsonData, GatePassMain.class);

			log.info("Received DTO: {}", dto);
			log.info("Received GatePassMain: {}", gatePassMain);

			// Set created by
			// User user = (User) request.getSession().getAttribute("user");
			// gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));

			// ===== SET DOCUMENT FLAGS / NAMES =====
			gatePassMain.setExitLetterDocName(exitFile != null && !exitFile.isEmpty() ? "exitletter" : "");
			gatePassMain.setFNFDocName(fnfFile != null && !fnfFile.isEmpty() ? "fnf" : "");
			gatePassMain.setFeedbackFormDocName(feedbackFile != null && !feedbackFile.isEmpty() ? "feedback" : "");
			gatePassMain
					.setRateManagerDocName(rateManagerFile != null && !rateManagerFile.isEmpty() ? "ratemanager" : "");
			gatePassMain.setLOCDocName(locFile != null && !locFile.isEmpty() ? "loc" : "");

			// ===== SAVE GATEPASSMAIN ENTITY =====
			boolean status = workmenService.updateGatePassMainWithCancelReasoningTab(dto, exitFile, fnfFile,
					feedbackFile, rateManagerFile, locFile);
			if (status) {
				uploadCancelReasoningDocuments(exitFile, fnfFile, feedbackFile, rateManagerFile, locFile,
						String.valueOf(user.getUserId()), dto.getTransactionId());
			} else {
				return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to update GatePassMain");
			}

			result = workmenService.gatePassAction(dto);

			if (null != result) {

				if (dto.getGatePassType().equals(GatePassType.CREATE.getStatus())) {
					result = "contractWorkmen/view";

				} else if (dto.getGatePassType().equals(GatePassType.CANCEL.getStatus())) {
					result = "contractWorkmen/cancelView";

				} else if (dto.getGatePassType().equals(GatePassType.BLOCK.getStatus())) {
					result = "contractWorkmen/blockView";

				} else if (dto.getGatePassType().equals(GatePassType.UNBLOCK.getStatus())) {
					result = "contractWorkmen/unblockView";

				} else if (dto.getGatePassType().equals(GatePassType.BLACKLIST.getStatus())) {
					result = "contractWorkmen/blackView";

				} else if (dto.getGatePassType().equals(GatePassType.DEBLACKLIST.getStatus())) {
					result = "contractWorkmen/deblackView";

				} else if (dto.getGatePassType().equals(GatePassType.LOSTORDAMAGE.getStatus())) {
					result = "contractWorkmen/lostView";

				} else if (dto.getGatePassType().equals(GatePassType.RENEW.getStatus())) {
					result = "contractWorkmen/renewView";
				}

				return new ResponseEntity<>(result, HttpStatus.OK);
			}

			return new ResponseEntity<>(HttpStatus.NO_CONTENT);

		} catch (Exception e) {
			log.error("Error saving data", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@PostMapping("/gatePassAction")
	public ResponseEntity<String> gatePassAction(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "attachmentOfReference", required = false) MultipartFile attachmentOfReference,
			HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		String result = null;
		GatePassActionDto dto = null;
		GatePassMain gatePassMain = null;

		try {
			ObjectMapper mapper = new ObjectMapper();

			// Parse JSON into DTO (for workflow)
			dto = mapper.readValue(jsonData, GatePassActionDto.class);

			// Parse JSON into GatePassMain (for DB entity)
			gatePassMain = mapper.readValue(jsonData, GatePassMain.class);

			log.info("Received DTO: {}", dto);
			log.info("Received GatePassMain: {}", gatePassMain);

			// Set created by
			// User user = (User) request.getSession().getAttribute("user");
			// gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));

			// ===== SET DOCUMENT FLAGS / NAMES =====
			gatePassMain.setAttachmentOfReference(
					attachmentOfReference != null && !attachmentOfReference.isEmpty() ? "attachmentOfReference" : "");

			// ===== SAVE GATEPASSMAIN ENTITY =====
			boolean status = workmenService.updateGatePassMainWithReasoningTab(dto, attachmentOfReference);
			if (status) {
				uploadReasoningDocuments(attachmentOfReference, String.valueOf(user.getUserId()),
						dto.getTransactionId());
			} else {
				return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to update GatePassMain");
			}

			result = workmenService.gatePassAction(dto);

			if (null != result) {

				if (dto.getGatePassType().equals(GatePassType.CREATE.getStatus())) {
					result = "contractWorkmen/view";

				} else if (dto.getGatePassType().equals(GatePassType.CANCEL.getStatus())) {
					result = "contractWorkmen/cancelView";

				} else if (dto.getGatePassType().equals(GatePassType.BLOCK.getStatus())) {
					result = "contractWorkmen/blockView";

				} else if (dto.getGatePassType().equals(GatePassType.UNBLOCK.getStatus())) {
					result = "contractWorkmen/unblockView";

				} else if (dto.getGatePassType().equals(GatePassType.BLACKLIST.getStatus())) {
					result = "contractWorkmen/blackView";

				} else if (dto.getGatePassType().equals(GatePassType.DEBLACKLIST.getStatus())) {
					result = "contractWorkmen/deblackView";

				} else if (dto.getGatePassType().equals(GatePassType.LOSTORDAMAGE.getStatus())) {
					result = "contractWorkmen/lostView";

				} else if (dto.getGatePassType().equals(GatePassType.RENEW.getStatus())) {
					result = "contractWorkmen/renewView";
				}

				return new ResponseEntity<>(result, HttpStatus.OK);
			}

			return new ResponseEntity<>(HttpStatus.NO_CONTENT);

		} catch (Exception e) {
			log.error("Error saving data", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@GetMapping("/blockListFilter")
	public String blockListFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());
		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/blockListFilter");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/blockListing";
	}

	@PostMapping("/blockList")
	public ResponseEntity<List<GatePassListingDto>> blockList(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassActionListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.BLOCK.getStatus(),
						GatePassType.CREATE.getStatus(), GatePassType.RENEW.getStatus(),
						GatePassType.BULKRENEW.getStatus(), contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.BLOCK.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/unblockListFilter")
	public String unblockListFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());
		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/unblockListFilter");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/unblockListing";
	}

	@PostMapping("/unblockList")
	public ResponseEntity<List<GatePassListingDto>> unblockList(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassUnblockDeblackListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.UNBLOCK.getStatus(),
						GatePassType.BLOCK.getStatus(), " ", contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.UNBLOCK.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(listDto, HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
		// listDto =
		// workmenService.getGatePassListingForApprovers(user,GatePassType.UNBLOCK.getStatus());

	}

	@GetMapping("/blackListFilter")
	public String blackListFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());
		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/blackListFilter");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/blackListing";
	}

	@PostMapping("/blackList")
	public ResponseEntity<List<GatePassListingDto>> blackList(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassActionListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.BLACKLIST.getStatus(),
						GatePassType.CREATE.getStatus(), GatePassType.RENEW.getStatus(),
						GatePassType.BULKRENEW.getStatus(), contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.BLACKLIST.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
		// listDto =
		// workmenService.getGatePassListingForApprovers(user,GatePassType.BLACKLIST.getStatus());

	}

	@GetMapping("/deblackListFilter")
	public String deblackListFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());
		List<PrincipalEmployer> listDtos = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/deblackListFilter");
		listDtos = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/deblackListing";
	}

	@PostMapping("/deblackList")
	public ResponseEntity<List<GatePassListingDto>> deblackList(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassUnblockDeblackListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.DEBLACKLIST.getStatus(),
						GatePassType.BLACKLIST.getStatus(), " ", contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.DEBLACKLIST.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(listDto, HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
		// listDto =
		// workmenService.getGatePassListingForApprovers(user,GatePassType.DEBLACKLIST.getStatus());

	}

	@GetMapping("/cancelFilter")
	public String cancelFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());
		List<PrincipalEmployer> listDtos = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/cancelFilter");
		listDtos = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/cancelListing";
	}

	@PostMapping("/cancel")
	public ResponseEntity<List<GatePassListingDto>> cancel(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassActionListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.CANCEL.getStatus(),
						GatePassType.CREATE.getStatus(), GatePassType.RENEW.getStatus(),
						GatePassType.BULKRENEW.getStatus(), contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.CANCEL.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

		// listDto =
		// workmenService.getGatePassListingForApprovers(user,GatePassType.CANCEL.getStatus());
	}

	@GetMapping("/lostordamageFilter")
	public String lostordamageFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		List<PrincipalEmployer> listDtos = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/lostordamageFilter");
		listDtos = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);
		return "contractWorkmen/lostListing";
	}

	@PostMapping("/lostordamage")
	public ResponseEntity<List<GatePassListingDto>> lostordamage(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {
		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				listDto = workmenService.getGatePassActionListingDetails(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.LOSTORDAMAGE.getStatus(),
						GatePassType.CREATE.getStatus(), GatePassType.RENEW.getStatus(),
						GatePassType.BULKRENEW.getStatus(), contList);

			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.LOSTORDAMAGE.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
		// listDto =
		// workmenService.getGatePassListingForApprovers(user,GatePassType.LOSTORDAMAGE.getStatus());

	}

	@GetMapping("/cancelview/{gatePassId}/{mode}")
	public String cancelviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.CANCEL.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			request.setAttribute("mode", mode);
			String oldTransactionId = workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {

				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();

				request.setAttribute("imagePath", profilePicFilePath);
			}
			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("CAN".equals(gmType)) {
					gatePassMainObj.setReasoning(generalMaster.getGmName());
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("CAN", "can");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.CANCEL.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.CANCEL.getStatus(), gatePassMainObj.getComments());

			}
			request.setAttribute("approvers", approvers);

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + gatePassId);

		return "contractWorkmen/cancelView";

	}

	@GetMapping("/blockview/{gatePassId}/{mode}")
	public String blockviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.BLOCK.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);
			request.setAttribute("mode", mode);
			// String oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}
			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("BLK".equals(gmType)) {
					gatePassMainObj.setReasoning(generalMaster.getGmName());
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("BLK", "blk");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.BLOCK.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.BLOCK.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);
		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + gatePassId);

		return "contractWorkmen/blockView";

	}

	@GetMapping("/unblockview/{gatePassId}/{mode}")
	public String unblockviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.UNBLOCK.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);
			request.setAttribute("mode", mode);
			// String oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("UBLK".equals(gmType)) {
					gatePassMainObj.setReasoning(generalMaster.getGmName());
				} else if ("BLK".equals(gmType)) {
					if (gatePassMainObj.getGatePassAction().equals(GatePassType.BLOCK.getStatus())) {
						gatePassMainObj.setReasoning("");
					}
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}

			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("UBLK", "ublk");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.UNBLOCK.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.UNBLOCK.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + transactionId);

		return "contractWorkmen/unblockView";

	}

	@GetMapping("/blackview/{gatePassId}/{mode}")
	public String blackviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.BLACKLIST.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);
			request.setAttribute("mode", mode);
			// String oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("BL".equals(gmType)) {
					gatePassMainObj.setReasoning(generalMaster.getGmName());
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("BL", "bl");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.BLACKLIST.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.BLACKLIST.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);
		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + transactionId);

		return "contractWorkmen/blackView";

	}

	@GetMapping("/deblackview/{gatePassId}/{mode}")
	public String deblackviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.DEBLACKLIST.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			request.setAttribute("mode", mode);
			// String oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("DBL".equals(gmType)) {
					gatePassMainObj.setReasoning(generalMaster.getGmName());
				} else if ("BL".equals(gmType)) {
					if (gatePassMainObj.getGatePassAction().equals(GatePassType.BLACKLIST.getStatus())) {
						gatePassMainObj.setReasoning("");
					}
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("DBL", "dbl");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.DEBLACKLIST.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.DEBLACKLIST.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + transactionId);

		return "contractWorkmen/deblackView";

	}

	@GetMapping("/lostordamageview/{gatePassId}/{mode}")
	public String lostordamageviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			if (mode.equals("add")) {
				transactionId = workmenService.generateTransactionId();
			} else {
				transactionId = workmenService.getTransactionIdByGPId(gatePassId,
						GatePassType.LOSTORDAMAGE.getStatus());
			}
			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			request.setAttribute("mode", mode);
			// String oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassId);
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			String renewTrans = workmenService.getRenewTransactionIfExists(gatePassId);
			if (null != renewTrans) {
				oldTransactionId = renewTrans;
				gatePassMainObj.setOldTransactionId(oldTransactionId);
			}
			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				}
			}

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + transactionId);

		return "contractWorkmen/lostView";

	}

	@PostMapping("/uploadImage")
	@ResponseBody
	public String handleFileUpload(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return "No file selected or file is empty.";
		}

		try {
			String uploadPath = ROOT_DIRECTORY + "user01/GP1234/";
			File uploadDir = new File(uploadPath);
			if (!uploadDir.exists())
				uploadDir.mkdirs();

			String filePath = uploadPath + File.separator + file.getOriginalFilename();
			file.transferTo(new File(filePath));

			return "File uploaded successfully: " + file.getOriginalFilename();
		} catch (IOException e) {
			e.printStackTrace();
			return "Error uploading file: " + e.getMessage();
		}
	}

	@PostMapping("/draftGatePass")
	public ResponseEntity<String> draftGatePass(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "aadharFile", required = false) MultipartFile aadharFile,
			@RequestParam(value = "policeFile", required = false) MultipartFile policeFile,
			@RequestParam(value = "profilePic", required = false) MultipartFile profilePic,
			@RequestParam(value = "appointmentFile", required = false) MultipartFile appointmentFile,
			@RequestParam(value = "additionalFiles", required = false) List<MultipartFile> additionalFiles,
			@RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
			@RequestParam("remainingDocTypes") String remainingDocTypesJson, HttpServletRequest request,
			HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		String transactionId = null;
		GatePassMain gatePassMain;

		try {
			// Convert the JSON string back to the GatePassMain object
			ObjectMapper objectMapper = new ObjectMapper();
			gatePassMain = objectMapper.readValue(jsonData, GatePassMain.class);
			List<String> remainingDocTypes = objectMapper.readValue(remainingDocTypesJson, List.class);
			// Log the received GatePassMain object
			log.info("Received GatePassMain: {}", gatePassMain);

			GatePassMain existing = workmenService
					.getIndividualContractWorkmenDraftDetails(gatePassMain.getTransactionId());

			gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));
			gatePassMain.setAadharDocName((aadharFile != null && !aadharFile.isEmpty()) ? "aadhar"
					: existing != null ? existing.getAadharDocName() : "");

			gatePassMain.setPoliceVerificationDocName((policeFile != null && !policeFile.isEmpty()) ? "police"
					: existing != null ? existing.getPoliceVerificationDocName() : "");

			gatePassMain.setAppointmentDocName((appointmentFile != null && !appointmentFile.isEmpty()) ? "appointment"
					: existing != null ? existing.getAppointmentDocName() : "");

			// ✅ PROFILE (ORIGINAL FILENAME)
			if (profilePic != null && !profilePic.isEmpty()) {
				gatePassMain.setPhotoName(profilePic.getOriginalFilename());
			} else if (existing != null) {
				gatePassMain.setPhotoName(existing.getPhotoName());
			} else {
				gatePassMain.setPhotoName("");
			}

			// Mapping document types to their corresponding setter methods
			Map<String, Consumer<String>> docTypeSetterMap = new HashMap<>();
			docTypeSetterMap.put("Bank", gatePassMain::setBankDocName);
			docTypeSetterMap.put("Id2", gatePassMain::setIdProof2DocName);
			docTypeSetterMap.put("Other", gatePassMain::setOtherDocName);
			docTypeSetterMap.put("Medical", gatePassMain::setMedicalDocName);
			docTypeSetterMap.put("Education", gatePassMain::setEducationDocName);
			docTypeSetterMap.put("Training", gatePassMain::setTrainingDocName);
			docTypeSetterMap.put("Form11", gatePassMain::setForm11DocName);

			// ✅ STEP 2: Map setters
			Map<String, Consumer<String>> setterMap = new HashMap<>();
			setterMap.put("bank", gatePassMain::setBankDocName);
			setterMap.put("id2", gatePassMain::setIdProof2DocName);
			setterMap.put("other", gatePassMain::setOtherDocName);
			setterMap.put("medical", gatePassMain::setMedicalDocName);
			setterMap.put("education", gatePassMain::setEducationDocName);
			setterMap.put("training", gatePassMain::setTrainingDocName);
			setterMap.put("form11", gatePassMain::setForm11DocName);

			// ✅ STEP 3: Existing values map
			Map<String, String> existingMap = new HashMap<>();
			if (existing != null) {
				existingMap.put("bank", existing.getBankDocName());
				existingMap.put("id2", existing.getIdProof2DocName());
				existingMap.put("other", existing.getOtherDocName());
				existingMap.put("medical", existing.getMedicalDocName());
				existingMap.put("education", existing.getEducationDocName());
				existingMap.put("training", existing.getTrainingDocName());
				existingMap.put("form11", existing.getForm11DocName());
			}

			// ✅ STEP 4: Track newly uploaded
			Set<String> uploadedNow = new HashSet<>();

			if (additionalFiles != null && documentTypes != null) {
				for (int i = 0; i < additionalFiles.size(); i++) {
					MultipartFile file = additionalFiles.get(i);
					String docType = documentTypes.get(i).toLowerCase();

					if (file != null && !file.isEmpty()) {
						setterMap.get(docType).accept(docType);
						uploadedNow.add(docType);
					}
				}
			}

			// ✅ STEP 5: Final decision (MOST IMPORTANT)
			for (String docType : setterMap.keySet()) {

				if (uploadedNow.contains(docType)) {
					// ✅ Already handled
					continue;
				}

				if (remainingDocTypes.contains(docType)) {
					// ✅ Keep existing
					setterMap.get(docType).accept(existingMap.get(docType));
				} else {
					// ❌ Removed → clear DB
					setterMap.get(docType).accept(null);
				}
			}

			// DETERMINE ISMW FROM ADDRESS PINCODE AND PE STATE
			String address = gatePassMain.getAddress();
			String unitId = gatePassMain.getUnitId();
			String ismw = workmenService.determineISMW(address, unitId);
			gatePassMain.setIsmw(ismw);
			log.info("ISMW calculated successfully. UnitId={}, Address={}, ISMW={}", unitId, address, ismw);

			transactionId = workmenService.draftGatePass(gatePassMain);

			if (transactionId != null) {
				if ((aadharFile != null && !aadharFile.isEmpty()) || (policeFile != null && !policeFile.isEmpty())
						|| (appointmentFile != null && !appointmentFile.isEmpty())
						|| (profilePic != null && !profilePic.isEmpty())) {
					uploadDocuments(aadharFile, policeFile, profilePic, appointmentFile,
							String.valueOf(user.getUserId()), transactionId);
				}
				// Upload additional files
				// if (additionalFiles != null && documentTypes != null) {
				uploadDraftAdditionalDocuments(additionalFiles, documentTypes, remainingDocTypes,
						String.valueOf(user.getUserId()), transactionId, existing);
				// }
				request.setAttribute("SUCCESS_MSG", "Gatepass drafted sucessfully.");
				return new ResponseEntity<>("contractWorkmen/list", HttpStatus.OK);
			}
			request.setAttribute("FAILED_MSG", "Failed to draft gatepass.");
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);

		} catch (Exception e) {
			log.error("Error saving data: ", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@GetMapping("/getDraftDetails/{transactionId}/{mode}")
	public String getDraftDetails(@PathVariable("transactionId") String transactionId,
			@PathVariable("mode") String mode, HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + transactionId);

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into getDraftGatePass" + user.getUserId());

		// String transactionId= workmenService.generateTransactionId();
		// request.setAttribute("transactionId", transactionId);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);

		List<CmsGeneralMaster> gmList2 = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList2.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout",
				// "ZONE", "Zone",
				"WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency"

		);

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});

		GatePassMain gatePassMainObj = workmenService.getIndividualContractWorkmenDraftDetails(transactionId);
		request.setAttribute("transactionId", gatePassMainObj.getTransactionId());
		request.setAttribute("GatePassObj", gatePassMainObj);

		List<Contractor> contractors = workmenService.getAllContractorBasedOnPE(gatePassMainObj.getUnitId(),
				user.getUserAccount());
		request.setAttribute("Contractors", contractors);
		List<Workorder> workorders = workmenService.getAllWorkordersBasedOnPEAndContractor(gatePassMainObj.getUnitId(),
				gatePassMainObj.getContractor());
		request.setAttribute("Workorders", workorders);
		List<Trade> trades = workmenService.getAllTradesBasedOnPE(gatePassMainObj.getUnitId());
		//request.setAttribute("Trades", trades);
		// Remove duplicate trades using Trade ID.
				// Preserve the existing Trade objects and sort by trade name.
				Map<String, Trade> uniqueTrades = new LinkedHashMap<>();

				if (trades != null) {
				    trades.stream().filter(Objects::nonNull).sorted(Comparator.comparing(
				                    Trade::getTradeName,Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
				            .forEach(trade -> uniqueTrades.putIfAbsent(trade.getTradeId(),trade));
				}
		request.setAttribute("Trades", new ArrayList<>(uniqueTrades.values()));
		
		List<MasterUser> eicList = workmenService.getAllEicManager(gatePassMainObj.getUnitId(),
				gatePassMainObj.getDepartment());
		request.setAttribute("Eic", eicList);
		List<CmsContractorWC> wcs = workmenService.getAllWCBasedOnPEAndCont(gatePassMainObj.getUnitId(),
				gatePassMainObj.getContractor(), gatePassMainObj.getWorkorder());
		request.setAttribute("Wcs", wcs);

		List<DeptMapping> skills = workmenService.getAllSkills(gatePassMainObj.getUnitId(), gatePassMainObj.getTrade());
		request.setAttribute("Skills", skills);
		List<DeptMapping> departments = workmenService.getAllDepartmentsOnPE(gatePassMainObj.getUnitId());

		List<Zone> zones = workmenService.getAllZonesBasedOnPE(gatePassMainObj.getUnitId());
		request.setAttribute("Zones", zones);

		List<PersonOrgLevel> dept = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
		List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area", new ArrayList<>());
		List<DeptMapping> loggedDept = new ArrayList<>();
		for (PersonOrgLevel p : dept) {
			DeptMapping d = new DeptMapping();
			d.setDepartment(p.getDescription());
			d.setDepartmentId(Integer.parseInt(p.getId()));
			loggedDept.add(d);
		}

		// Build Set<String> of logged dept IDs
		Set<String> loggedDeptIds = dept.stream().map(PersonOrgLevel::getId) // keep as String
				.collect(Collectors.toSet());

		// Filter departments
		Set<DeptMapping> depSet = departments.stream()
				.filter(d -> loggedDeptIds.contains(String.valueOf(d.getDepartmentId()))).collect(Collectors.toSet());

		request.setAttribute("Departments", depSet);
		List<DeptMapping> Subdept = workmenService.getAllSubDepartments(gatePassMainObj.getUnitId(),
				gatePassMainObj.getDepartment());

		List<DeptMapping> loggedSubDept = new ArrayList<>();
		for (PersonOrgLevel p : subdepartments) {
			DeptMapping d = new DeptMapping();
			d.setDepartment(p.getDescription());
			d.setDepartmentId(Integer.parseInt(p.getId()));
			loggedSubDept.add(d);
		}

		// Build Set<String> of logged dept IDs
		Set<String> loggedSubDeptIds = subdepartments.stream().map(PersonOrgLevel::getId) // keep as String
				.collect(Collectors.toSet());

		// Filter departments
		Set<DeptMapping> subdepSet = Subdept.stream()
				.filter(d -> loggedSubDeptIds.contains(String.valueOf(d.getSubDepartmentId())))
				.collect(Collectors.toSet());

		request.setAttribute("Subdept", subdepSet);

		Map<String, String> fileMap = getUploadedFiles(gatePassMainObj.getTransactionId(),
				gatePassMainObj.getCreatedBy());
		fileMap.put("profile", gatePassMainObj.getPhotoName());
		request.setAttribute("fileMap", fileMap);

		String folderPath = ROOT_DIRECTORY + user.getUserId() + "/" + transactionId + "/";
		Map<String, String> additionalFileMap = new HashMap<>();

		File folder = new File(folderPath);

		// ✅ Allowed additional doc types ONLY
		Set<String> validDocTypes = new HashSet<>(
				Arrays.asList("bank", "id2", "other", "medical", "education", "training", "form11"));

		if (folder.exists()) {
			for (File file : folder.listFiles()) {

				String name = file.getName().toLowerCase().trim();

				int dotIndex = name.lastIndexOf(".");
				if (dotIndex == -1)
					continue;

				String docType = name.substring(0, dotIndex);

				// ✅ ONLY allow additional docs
				if (validDocTypes.contains(docType)) {
					additionalFileMap.put(docType, file.getName());
				}
			}
		}

		request.setAttribute("additionalFileMap", additionalFileMap);
		System.out.println(additionalFileMap);
		if (mode.equals("regular")) {
			return "contractWorkmen/quickOBAdd";
		} else if (mode.equals("quick")) {
			return "contractWorkmen/quickOnboardingCreate";
		} else
			return "contractWorkmen/projectOnboarding";

	}

	@GetMapping("/renewFilter")
	public String renewFilter(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
		request.setAttribute("principalEmployers", peList);
		request.setAttribute("Dept", departments);

		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/renewFilter");

		request.setAttribute("UserPermission", rr);

		return "contractWorkmen/renewListing";
	}

	@PostMapping("/renewList")
	public ResponseEntity<List<GatePassListingDto>> renewList(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId, HttpServletRequest request,
			HttpServletResponse response) {

		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				// write union for renewal pending and renewed
				listDto = workmenService.getRenewListingDetails(String.valueOf(user.getUserId()),
						GatePassType.CREATE.getStatus(), GatePassStatus.APPROVED.getStatus(), deptId,
						principalEmployerId, contList);
			} else {
				listDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.RENEW.getStatus());
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/renew/{gatePassId}")
	public String renew(@PathVariable("gatePassId") String gatePassId, HttpServletRequest request,
			HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into getDraftGatePass" + user.getUserId());

		// String transactionId= workmenService.generateTransactionId();
		// request.setAttribute("transactionId", transactionId);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);

		List<CmsGeneralMaster> gmList2 = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList2.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout",
				// "ZONE", "Zone",
				"WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});

		GatePassMain gpm = workmenService.getIndividualContractWorkmenDetailsByGatePassIdRenew(gatePassId);
		GatePassMain gatePassMainObj = workmenService.getIndividualContractWorkmenDraftDetails(gpm.getTransactionId());
		String transactionId = workmenService.generateTransactionId();
		gpm.setTransactionId(transactionId);
		request.setAttribute("transactionId", transactionId);
		request.setAttribute("GatePassObj", gpm);

		List<Contractor> contractors = workmenService.getAllContractorBasedOnPE(gatePassMainObj.getUnitId(),
				user.getUserAccount());
		request.setAttribute("Contractors", contractors);
		List<Workorder> workorders = workmenService.getAllWorkordersBasedOnPEAndContractor(gatePassMainObj.getUnitId(),
				gatePassMainObj.getContractor());
		request.setAttribute("Workorders", workorders);
		List<Trade> trades = workmenService.getAllTradesBasedOnPE(gatePassMainObj.getUnitId());
		//request.setAttribute("Trades", trades);
		// Remove duplicate trades using Trade ID.
		// Preserve the existing Trade objects and sort by trade name.
		Map<String, Trade> uniqueTrades = new LinkedHashMap<>();

		if (trades != null) {
		    trades.stream().filter(Objects::nonNull).sorted(Comparator.comparing(
		                    Trade::getTradeName,Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
		            .forEach(trade -> uniqueTrades.putIfAbsent(trade.getTradeId(),trade));
		}
		request.setAttribute("Trades", new ArrayList<>(uniqueTrades.values()));
		List<MasterUser> eicList = workmenService.getAllEicManager(gatePassMainObj.getUnitId(),
				gatePassMainObj.getDepartment());
		request.setAttribute("Eic", eicList);
		List<CmsContractorWC> wcs = workmenService.getAllWCBasedOnPEAndCont(gatePassMainObj.getUnitId(),
				gatePassMainObj.getContractor(), gatePassMainObj.getWorkorder());
		request.setAttribute("Wcs", wcs);

		List<DeptMapping> skills = workmenService.getAllSkills(gatePassMainObj.getUnitId(), gatePassMainObj.getTrade());
		request.setAttribute("Skills", skills);

		List<Zone> zones = workmenService.getAllZonesBasedOnPE(gatePassMainObj.getUnitId());
		request.setAttribute("Zones", zones);
//	 List<DeptMapping> departments = workmenService.getAllDepartmentsOnPE(gatePassMainObj.getUnitId());
//	 request.setAttribute("Departments", departments);
//	 List<DeptMapping> Subdept = workmenService.getAllSubDepartments(gatePassMainObj.getUnitId(),gatePassMainObj.getDepartment());
//	 request.setAttribute("Subdept", Subdept);

		List<DeptMapping> departments = workmenService.getAllDepartmentsOnPE(gatePassMainObj.getUnitId());

		List<PersonOrgLevel> dept = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
		List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area", new ArrayList<>());
		List<DeptMapping> loggedDept = new ArrayList<>();
		for (PersonOrgLevel p : dept) {
			DeptMapping d = new DeptMapping();
			d.setDepartment(p.getDescription());
			d.setDepartmentId(Integer.parseInt(p.getId()));
			loggedDept.add(d);
		}

		// Build Set<String> of logged dept IDs
		Set<String> loggedDeptIds = dept.stream().map(PersonOrgLevel::getId) // keep as String
				.collect(Collectors.toSet());

		// Filter departments
		Set<DeptMapping> depSet = departments.stream()
				.filter(d -> loggedDeptIds.contains(String.valueOf(d.getDepartmentId()))).collect(Collectors.toSet());

		request.setAttribute("Departments", depSet);
		List<DeptMapping> Subdept = workmenService.getAllSubDepartments(gatePassMainObj.getUnitId(),
				gatePassMainObj.getDepartment());

		List<DeptMapping> loggedSubDept = new ArrayList<>();
		for (PersonOrgLevel p : subdepartments) {
			DeptMapping d = new DeptMapping();
			d.setDepartment(p.getDescription());
			d.setDepartmentId(Integer.parseInt(p.getId()));
			loggedSubDept.add(d);
		}

		// Build Set<String> of logged dept IDs
		Set<String> loggedSubDeptIds = subdepartments.stream().map(PersonOrgLevel::getId) // keep as String
				.collect(Collectors.toSet());

		// Filter departments
		Set<DeptMapping> subdepSet = Subdept.stream()
				.filter(d -> loggedSubDeptIds.contains(String.valueOf(d.getSubDepartmentId())))
				.collect(Collectors.toSet());

		request.setAttribute("Subdept", subdepSet);
		String oldTransactionId = workmenDao.getTransactionIdByGatePassId(gatePassId);
		if (null != gatePassMainObj.getPhotoName()) {
			String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
					+ gatePassMainObj.getPhotoName();
			request.setAttribute("imagePath", profilePicFilePath);
		}
		// Police Verification Date - Calculate whether the file is mandatory
		Object policeDateValue = gatePassMainObj.getPoliceVerificationDate();

		// Default to mandatory if the saved date is missing or invalid.
		boolean pvcMandatory = true;

		LocalDate savedPoliceDate = toLocalDate(policeDateValue);

		if (savedPoliceDate != null) {
		    LocalDate today = LocalDate.now();
		    LocalDate sixMonthsAgo = today.minusMonths(6);

		    // Within the last six months (including the boundary): optional.
		    // Older than six months: mandatory.
		    pvcMandatory = savedPoliceDate.isBefore(sixMonthsAgo);
		}

		// Pass the flag to the JSP through GatePassObj.
		gatePassMainObj.setPvcMandatory(pvcMandatory);

		request.setAttribute("GatePassObj", gatePassMainObj);
         System.out.println(pvcMandatory);
		log.info("Police Verification Date: {}, pvcMandatory: {}",policeDateValue, pvcMandatory);
		// List<Map<String, Object>> allVersionedDocs =
		// workmenService.getAllVersionedDocuments(oldTransactionId, user.getUserId());

		// ✅ Pass versioned documents to JSP
		// request.setAttribute("PreviousDocuments", allVersionedDocs);

		return "contractWorkmen/renew";
	}

	@PostMapping("/renewGatePass")
	public ResponseEntity<String> renewGatePass(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "aadharFile", required = false) MultipartFile aadharFile,
			@RequestParam(value = "policeFile", required = false) MultipartFile policeFile,
			@RequestParam(value = "profilePic", required = false) MultipartFile profilePic,
			@RequestParam(value = "appointmentFile", required = false) MultipartFile appointmentFile,
			@RequestParam(value = "additionalFiles", required = false) List<MultipartFile> additionalFiles,
			@RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
			HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		String transactionId = null;
		GatePassMain gatePassMain;

		try {
			// Convert the JSON string back to the GatePassMain object
			ObjectMapper objectMapper = new ObjectMapper();
			gatePassMain = objectMapper.readValue(jsonData, GatePassMain.class);

			// Log the received GatePassMain object
			log.info("Received GatePassMain: {}", gatePassMain);

			gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));
			gatePassMain.setAadharDocName(aadharFile != null && !aadharFile.isEmpty() ? "aadhar" : "");
			gatePassMain.setPoliceVerificationDocName(policeFile != null && !policeFile.isEmpty() ? "police" : "");
			gatePassMain
					.setPhotoName(profilePic != null && !profilePic.isEmpty() ? profilePic.getOriginalFilename() : "");
			gatePassMain
					.setAppointmentDocName(appointmentFile != null && !appointmentFile.isEmpty() ? "appointment" : "");
			// Mapping document types to their corresponding setter methods
			Map<String, Consumer<String>> docTypeSetterMap = new HashMap<>();
			docTypeSetterMap.put("Bank", gatePassMain::setBankDocName);
			docTypeSetterMap.put("Id2", gatePassMain::setIdProof2DocName);
			docTypeSetterMap.put("Other", gatePassMain::setOtherDocName);
			docTypeSetterMap.put("Medical", gatePassMain::setMedicalDocName);
			docTypeSetterMap.put("Education", gatePassMain::setEducationDocName);
			docTypeSetterMap.put("Training", gatePassMain::setTrainingDocName);
			docTypeSetterMap.put("Form11", gatePassMain::setForm11DocName);
			if (additionalFiles != null && !additionalFiles.isEmpty()) {
				// Set document names based on additionalFiles and documentTypes
				for (int i = 0; i < additionalFiles.size(); i++) {
					String docType = documentTypes.get(i);
					if (docType != null) {
						Consumer<String> setter = docTypeSetterMap.get(docType);
						if (setter != null) {
							setter.accept(docType);
						}
					}
				}
			}
			// DETERMINE ISMW FROM ADDRESS PINCODE AND PE STATE
			String address = gatePassMain.getAddress();
			String unitId = gatePassMain.getUnitId();
			String ismw = workmenService.determineISMW(address, unitId);
			gatePassMain.setIsmw(ismw);
			log.info("ISMW calculated successfully. UnitId={}, Address={}, ISMW={}", unitId, address, ismw);
			transactionId = workmenService.renewGatePass(gatePassMain);

			if (transactionId != null) {
				if (transactionId.contains("mandatory") || transactionId.contains("exceeded")
						|| transactionId.contains("Blocked") || transactionId.contains("Migrant")) {
					return new ResponseEntity<>(transactionId, HttpStatus.BAD_REQUEST);
				} else {

					// String
					// oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassMain.getGatePassId());
					if (aadharFile != null && !aadharFile.isEmpty() 
							//&& policeFile != null && !policeFile.isEmpty()
							&& appointmentFile != null && !appointmentFile.isEmpty()) {
						uploadDocuments(aadharFile, policeFile, profilePic, appointmentFile,
								String.valueOf(user.getUserId()), transactionId);
					}
					// Upload additional files
					if (additionalFiles != null && documentTypes != null) {
						uploadAdditionalDocuments(additionalFiles, documentTypes, String.valueOf(user.getUserId()),
								transactionId);
					}
					return new ResponseEntity<>("contractWorkmen/renewList", HttpStatus.OK);
				}
			}
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		} catch (Exception e) {
			log.error("Error saving data: ", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@GetMapping("/renewview/{gatePassId}")
	public String renewviewIndividualContractWorkmenDetails(@PathVariable("gatePassId") String gatePassId,
			HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewIndividualContractWorkmenDetails: " + gatePassId);
		GatePassMain gatePassMainObj = null;
		String transactionId = null;
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {

			gatePassMainObj = workmenService.getIndividualContractWorkmenDetailsByGatePassId(gatePassId);
			String oldTransactionId = gatePassMainObj.getTransactionId();
			gatePassMainObj.setOldTransactionId(oldTransactionId);
			transactionId = workmenService.getTransactionIdByGPId(gatePassId, GatePassType.RENEW.getStatus());
			gatePassMainObj.setTransactionId(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			if (null != gatePassMainObj.getPhotoName()) {

				String profilePicFilePath = null;
				if (GatePassType.CREATE.getStatus().equals(gatePassMainObj.getGatePassAction())
						|| GatePassType.PROJECT.getStatus().equals(gatePassMainObj.getGatePassAction()))
					profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + oldTransactionId + "/"
							+ gatePassMainObj.getPhotoName();
				else
					profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + transactionId + "/"
							+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ZONE".equals(gmType)) {
					gatePassMainObj.setZone(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("WAGECATEGORY".equals(gmType)) {
					gatePassMainObj.setWageCategory(generalMaster.getGmName());
				} else if ("BONUSPAYOUT".equals(gmType)) {
					gatePassMainObj.setBonusPayout(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("TRADE".equals(gmType)) {
					gatePassMainObj.setTrade(generalMaster.getGmName());
				} else if ("SKILL".equals(gmType)) {
					gatePassMainObj.setSkill(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				} else if ("ONBOARDINGDOCTYPE".equals(gmType)) {
					gatePassMainObj.setOnboardingDocType(generalMaster.getGmName());
				} else if ("PROFICIENCY".equals(gmType)) {
					gatePassMainObj.setProficiency(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("ONBOARDINGDOCTYPE", "onboardingDocType");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

			// ✅ Pass versioned documents to JSP
//    		 List<Map<String, Object>> allVersionedDocs = workmenService.getAllVersionedDocuments(transactionId, user.getUserId());
//    	     request.setAttribute("PreviousDocuments", allVersionedDocs);
//    	     
//    	     List<Map<String, Object>> renewDocsList=workmenDao.getRenewalDocs(transactionId);
//    	     Map<String, String> latestDocs = new HashMap<>();
//
//    	     for (Map<String, Object> doc : renewDocsList) {
//    	         String docType = doc.get("DOCTYPE").toString();   // PHOTO
//    	         String fileName = doc.get("FILENAME").toString(); // photo_V2.jpg
//
//    	         latestDocs.put(docType, fileName);  // Store latest version filename
//    	     }
//
//    	     // Send to JSP
//    	     request.setAttribute("LatestDocs", latestDocs);

			List<ApproverStatusDTO> approvers = new ArrayList<ApproverStatusDTO>();
			if (gatePassMainObj.getGatePassAction().equals(GatePassType.RENEW.getStatus())) {
				approvers = workmenService.getApprovalDetails(transactionId, gatePassMainObj.getUnitId(),
						GatePassType.RENEW.getStatus(), gatePassMainObj.getComments());
			}
			request.setAttribute("approvers", approvers);

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewIndividualContractWorkmenDetails: " + gatePassId);

		return "contractWorkmen/renewView";

	}

	public String getSurePassURL() {
		return QueryFileWatcher.getQuery("INITIALIZE_URL");
	}

	public String getToken() {
		return QueryFileWatcher.getQuery("INITIALIZE_TOKEN");
	}

	@PostMapping("/generateOtp")
	@ResponseBody
	public Map<String, Object> generateOtp(@RequestBody Map<String, String> requestBody, HttpSession session) {
		String aadhaarNumber = requestBody.get("aadhaarNumber");
		String surepassUrl = getSurePassURL();
		String token = getToken();
		RestTemplate restTemplate = new RestTemplate();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set("Authorization", token);

		Map<String, String> payload = new HashMap<>();
		payload.put("id_number", aadhaarNumber);

		HttpEntity<Map<String, String>> entity = new HttpEntity<>(payload, headers);

		Map<String, Object> responseMap = new HashMap<>();

		try {
			ResponseEntity<Map> responseEntity = restTemplate.exchange(surepassUrl, HttpMethod.POST, entity, Map.class);
			Map<String, Object> responseBody = responseEntity.getBody();

			Map<String, Object> dataMap = (Map<String, Object>) responseBody.get("data");

			// Store client_id in session for later use in verify OTP
			if (dataMap != null && dataMap.containsKey("client_id")) {
				session.setAttribute("aadhaarClientId", dataMap.get("client_id"));
			}

			responseMap.put("success", responseBody.get("success"));
			responseMap.put("message", responseBody.get("message"));
			responseMap.put("statusCode", responseBody.get("status_code"));
			responseMap.put("status", dataMap != null ? dataMap.get("status") : null);

		} catch (HttpClientErrorException ex) {
			try {
				Map<String, Object> errorBody = new ObjectMapper().readValue(ex.getResponseBodyAsString(), Map.class);
				Map<String, Object> dataMap = (Map<String, Object>) errorBody.get("data");

				// Store client_id even in error case (if available)
				if (dataMap != null && dataMap.containsKey("client_id")) {
					session.setAttribute("aadhaarClientId", dataMap.get("client_id"));
				}

				responseMap.put("success", false);
				responseMap.put("message", errorBody.get("message"));
				responseMap.put("statusCode", errorBody.get("status_code"));
				responseMap.put("status", dataMap != null ? dataMap.get("status") : null);

			} catch (Exception e) {
				responseMap.put("success", false);
				responseMap.put("message", "Unable to parse error response.");
				responseMap.put("statusCode", 500);
			}
		} catch (Exception e) {
			responseMap.put("success", false);
			responseMap.put("message", "Internal server error occurred.");
			responseMap.put("statusCode", 500);
		}

		return responseMap;
	}

	@PostMapping("/verifyOtp")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> verifyOtp(@RequestBody Map<String, String> requestData,
			HttpSession session) {
		String otp = requestData.get("otp");
		String clientId = (String) session.getAttribute("aadhaarClientId");

		Map<String, Object> result = workmenService.verifyOtpWithSurepass(clientId, otp);
		return ResponseEntity.ok(result);
	}

	@GetMapping("/checkAadharExists")
	@ResponseBody
	public Map<String, Boolean> checkAadharExists(@RequestParam("aadharNumber") String aadharNumber,
			@RequestParam("transactionId") String transactionId) {
		boolean exists = workmenService.isAadharExists(aadharNumber, transactionId);
		Map<String, Boolean> response = new HashMap<>();
		response.put("exists", exists);
		return response;
	}

	// quickOnboardingList
	@GetMapping("/quickOnboardingList")
	public String quickOnboardingList(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/quickOnboardingList");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);

		return "contractWorkmen/quickOnboardingList";
	}
	// quickOnboardingList

	@GetMapping("/quickOnboardingCreation")
	public String quickOnboardingCreation(HttpServletRequest request, HttpServletResponse response) {

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into addQuickOBForm" + user.getUserId());

		String transactionId = workmenService.generateTransactionId();
		request.setAttribute("transactionId", transactionId);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);

		List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout", "ZONE", "Zone", "WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});
		return "contractWorkmen/quickOnboardingCreate";
	}

	@GetMapping("/checkUanExists")
	@ResponseBody
	public Map<String, Object> checkUanExists(@RequestParam("uan") String uan,
			@RequestParam("aadharNumber") String aadharNumber) {
		Map<String, Object> response = new HashMap<>();
		String otherAadhar = workmenService.getOtherAadharLinkedToUan(uan, aadharNumber);

		if (otherAadhar != null) {
			response.put("exists", true);
			response.put("otherAadhar", otherAadhar);
		} else {
			response.put("exists", false);
		}

		return response;
	}

	@GetMapping("/checkpfNumberExists")
	@ResponseBody
	public Map<String, Object> checkpfNumberExists(@RequestParam("pfNumber") String pfNumber,
			@RequestParam("aadharNumber") String aadharNumber) {
		Map<String, Object> response = new HashMap<>();
		String otherAadhar = workmenService.getOtherAadharLinkedTopfNumber(pfNumber, aadharNumber);

		if (otherAadhar != null) {
			response.put("exists", true);
			response.put("otherAadhar", otherAadhar);
		} else {
			response.put("exists", false);
		}

		return response;
	}

	@GetMapping("/quickOnboardingListDashboardNav")
	public String quickOnboardingListDashboardNav(HttpServletRequest request, HttpServletResponse response,
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId) {
		String type = "quick";
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
			deptId = null;
		}

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/quickOnboardingList");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		request.setAttribute("Dept", departments);
		request.setAttribute("selectedPE", principalEmployerId);
		request.setAttribute("selectedDept", deptId);

		List<GatePassListingDto> gplistDto = new ArrayList<GatePassListingDto>();
		if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
			// gplistDto=
			// workmenService.getGatePassListingDetails(principalEmployerId,deptId,String.valueOf(user.getUserId()),GatePassType.CREATE.getStatus(),type);
		} else {
			gplistDto = workmenService.getGatePassListingForApprovers(principalEmployerId, deptId, user,
					GatePassType.CREATE.getStatus(), type);
		}
		request.setAttribute("GatePassListingDto", gplistDto);
		return "contractWorkmen/quickOnboardingList";
	}

	@GetMapping("/regOnboardingListDashboardNav")
	public String regOnboardingListDashboardNav(HttpServletRequest request, HttpServletResponse response,
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
			deptId = null;
		}
		String type = "regular";
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/list");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		request.setAttribute("Dept", departments);
		request.setAttribute("selectedPE", principalEmployerId);
		request.setAttribute("selectedDept", deptId);

		List<GatePassListingDto> gplistDto = new ArrayList<GatePassListingDto>();
		if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
			// gplistDto=
			// workmenService.getGatePassListingDetails(principalEmployerId,deptId,String.valueOf(user.getUserId()),GatePassType.CREATE.getStatus(),type);
		} else {
			gplistDto = workmenService.getGatePassListingForApprovers(principalEmployerId, deptId, user,
					GatePassType.CREATE.getStatus(), type);
		}
		request.setAttribute("GatePassListingDto", gplistDto);
		return "contractWorkmen/approverList";
	}

	@GetMapping("/gatepassActionListDashboardNav")
	public String gatepassActionListDashboardNav(HttpServletRequest request, HttpServletResponse response,
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId,
			@RequestParam(value = "action", required = false) String action) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
			deptId = null;
		}
		String result = null;
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		List<GatePassListingDto> gplistDto = new ArrayList<GatePassListingDto>();
		if (action.equals(GatePassType.BLOCK.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/blockListFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.BLOCK.getStatus());
			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.BLOCK.getStatus());
			}
			result = "contractWorkmen/blockListing";
		} else if (action.equals(GatePassType.UNBLOCK.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/unblockListFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.UNBLOCK.getStatus());

			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.UNBLOCK.getStatus());
			}
			result = "contractWorkmen/unblockListing";
		} else if (action.equals(GatePassType.BLACKLIST.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/blackListFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.BLACKLIST.getStatus());

			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.BLACKLIST.getStatus());
			}
			result = "contractWorkmen/blackListing";
		} else if (action.equals(GatePassType.DEBLACKLIST.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/deblackListFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.DEBLACKLIST.getStatus());

			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.DEBLACKLIST.getStatus());
			}
			result = "contractWorkmen/deblackListing";
		} else if (action.equals(GatePassType.CANCEL.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/cancelFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.CANCEL.getStatus());

			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.CANCEL.getStatus());
			}
			result = "contractWorkmen/cancelListing";
		} else if (action.equals(GatePassType.LOSTORDAMAGE.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/lostordamageFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				gplistDto = workmenService.getGatePassActionListingDetailsForDashboardNav(principalEmployerId, deptId,
						String.valueOf(user.getUserId()), GatePassType.LOSTORDAMAGE.getStatus());

			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.LOSTORDAMAGE.getStatus());
			}
			result = "contractWorkmen/lostListing";
		} else if (action.equals(GatePassType.RENEW.getStatus())) {
			rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/renewFilter");
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				// write union for renewal pending and renewed
				// gplistDto= workmenService.getRenewListingDetails(
				// String.valueOf(user.getUserId()), GatePassType.CREATE.getStatus(),
				// GatePassStatus.APPROVED.getStatus(), deptId, principalEmployerId) ;
			} else {
				gplistDto = workmenService.getGatePassActionListingForApprovers(principalEmployerId, deptId, user,
						GatePassType.RENEW.getStatus());
			}
			result = "contractWorkmen/renewListing";
		}
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		request.setAttribute("Dept", departments);
		request.setAttribute("selectedPE", principalEmployerId);
		request.setAttribute("selectedDept", deptId);
		request.setAttribute("GatePassListingDto", gplistDto);
		return result;
	}

	@GetMapping("/demo")
	public String demo(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user1 = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		String type = "regular";
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user1.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new ArrayList<>());
		String principalEmployerId = peList.get(0).getId();
		String deptId = departments.get(0).getId();
		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user1.getRoleId(), "/contractworkmen/list");
		listDto = peService.getAllPrincipalEmployer(user1.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		request.setAttribute("Dept", departments);
		request.setAttribute("selectedPE", principalEmployerId);
		request.setAttribute("selectedDept", deptId);

		List<GatePassListingDto> gplistDto = new ArrayList<GatePassListingDto>();
		if (user1.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
			// gplistDto=
			// workmenService.getGatePassListingDetails(principalEmployerId,deptId,String.valueOf(user1.getUserId()),GatePassType.CREATE.getStatus(),type);
		} else {
			gplistDto = workmenService.getGatePassListingForApprovers(principalEmployerId, deptId, user1,
					GatePassType.CREATE.getStatus(), type);
		}
		request.setAttribute("GatePassListingDto", gplistDto);
		return "contractWorkmen/approverList";
	}

	@PostMapping("/generateToken")
	@ResponseBody
	public Map<String, Object> generateToken(@RequestBody Map<String, String> requestBody, HttpSession session) {
		String aadhaarNumber = requestBody.get("aadhaarNumber");
		String surepassUrl = getSurePassURL();
		String token = getToken();
		RestTemplate restTemplate = new RestTemplate();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set("Authorization", token);

		// Create outer payload object
		RequestPayload payload = new RequestPayload();

		// Create inner data object
		RequestPayload.Data data = new RequestPayload.Data();
		data.setSignup_flow(true);
		data.setLogo_url("https://dot1.in/img/dot1.png");
		data.setSkip_main_screen(false);
		data.setExpiry_minutes(10);
		// Set inner object to outer
		payload.setData(data);

		HttpEntity<RequestPayload> entity = new HttpEntity<>(payload, headers);

		Map<String, Object> responseMap = new HashMap<>();

		try {
			ResponseEntity<Map> responseEntity = restTemplate.exchange(surepassUrl, HttpMethod.POST, entity, Map.class);
			Map<String, Object> responseBody = responseEntity.getBody();

			Map<String, Object> dataMap = (Map<String, Object>) responseBody.get("data");

			// Store client_id in session for later use in verify OTP
			if (dataMap != null && dataMap.containsKey("client_id")) {
				session.setAttribute("aadhaarClientId", dataMap.get("client_id"));
				String newtoken = String.valueOf(dataMap.get("token"));
				String newUrl = String.valueOf(dataMap.get("url"));
				responseMap.put("token", newtoken);
				responseMap.put("url", newUrl);
			}

			responseMap.put("success", responseBody.get("success"));
			responseMap.put("message", responseBody.get("message"));
			responseMap.put("status_code", responseBody.get("status_code"));
			responseMap.put("status", dataMap != null ? dataMap.get("status") : null);

		} catch (HttpClientErrorException ex) {
			try {
				Map<String, Object> errorBody = new ObjectMapper().readValue(ex.getResponseBodyAsString(), Map.class);
				Map<String, Object> dataMap = (Map<String, Object>) errorBody.get("data");

				// Store client_id even in error case (if available)
				if (dataMap != null && dataMap.containsKey("client_id")) {
					session.setAttribute("aadhaarClientId", dataMap.get("client_id"));
				}

				responseMap.put("success", false);
				responseMap.put("message", errorBody.get("message"));
				responseMap.put("status_code", errorBody.get("status_code"));
				responseMap.put("status", dataMap != null ? dataMap.get("status") : null);

			} catch (Exception e) {
				responseMap.put("success", false);
				responseMap.put("message", "Unable to parse error response.");
				responseMap.put("status_code", 500);
			}
		} catch (Exception e) {
			responseMap.put("success", false);
			responseMap.put("message", "Internal server error occurred.");
			responseMap.put("status_code", 500);
		}

		return responseMap;
	}

//    @GetMapping("/digi")
//    public String digi(@RequestParam(value = "token", required = false) String redirectUrl,
//                               HttpServletRequest request) {
//        request.setAttribute("token", redirectUrl);
//        // This resolves to /WEB-INF/view/contractWorkmen/digi.jsp
//        return "contractWorkmen/digi";
//    }

//    @GetMapping("/digilocker")
//    public String loadDigiPage1(@RequestParam(value = "url", required = false) String redirectUrl,
//                               HttpServletRequest request) {
//        request.setAttribute("redirectUrl", redirectUrl);
//        // This resolves to /WEB-INF/view/contractWorkmen/digi.jsp
//        return "contractWorkmen/digilocker";
//    }

	public String getDownloadURL() {
		return QueryFileWatcher.getQuery("DOWNLOAD_URL");
	}

	@GetMapping("/digiClientId")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> digiClientId(@RequestParam(value = "id", required = false) String id) {

		String surepassUrl = getDownloadURL() + "/" + id;
		System.out.println("URL is:" + surepassUrl);
		String token = getToken();
		RestTemplate restTemplate = new RestTemplate();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set("Authorization", token);

		HttpEntity<String> entity = new HttpEntity<>(headers);

		Map<String, Object> responseMap = new HashMap<>();

		try {
			ResponseEntity<Map> responseEntity = restTemplate.exchange(surepassUrl, HttpMethod.GET, entity, Map.class);

			Map<String, Object> responseBody = responseEntity.getBody();
			Map<String, Object> dataMap = (Map<String, Object>) responseBody.get("data");

			responseMap.put("success", true);
			responseMap.put("data", dataMap);
			responseMap.put("firstName", dataMap.get(token));

		} catch (Exception e) {
			e.printStackTrace();
			responseMap.put("success", false);
			responseMap.put("error", e.getMessage());
		}

		return ResponseEntity.ok(responseMap);
	}

	@GetMapping("/downloadPreviousDoc")
	public void downloadPreviousDoc(@RequestParam("transactionId") String transactionId,
			@RequestParam("fileName") String fileName, HttpServletResponse response, HttpServletRequest request)
			throws IOException {

		HttpSession session = request.getSession(false);
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		if (user == null || fileName == null || fileName.trim().isEmpty()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request");
			System.out.println(response);
			return;
		}

		// Construct secure file path
		String baseDir = "D:/wfd_cwfm/ep_docs/" + user.getUserId() + "/" + transactionId + "/";
		File file = new File(baseDir, fileName);

		if (!file.exists() || !file.isFile()) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found");
			System.out.println(response);
			return;
		}

		// Detect MIME type dynamically
		String mimeType = request.getServletContext().getMimeType(file.getName());
		if (mimeType == null) {
			mimeType = "application/octet-stream";
		}

		response.setContentType(mimeType);
		response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
		response.setContentLengthLong(file.length());

		try (FileInputStream in = new FileInputStream(file); OutputStream out = response.getOutputStream()) {
			byte[] buffer = new byte[8192];
			int bytesRead;
			while ((bytesRead = in.read(buffer)) != -1) {
				out.write(buffer, 0, bytesRead);
			}
		}
	}

	public String uploadRenewDocuments(MultipartFile aadharFile, MultipartFile policeFile, MultipartFile profilePic,
			String userId, String gatePassId) {

		// Create directory path
		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Ensure the directory exists, if not create it
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			// Save Aadhar PDF
			if (!aadharFile.isEmpty()) {
				String aadharFilePath = directoryPath + "aadharV.pdf";
				saveFile(aadharFile, aadharFilePath);
			}

			// Save Police Verification PDF
			if (!policeFile.isEmpty()) {
				String policeFilePath = directoryPath + "policeV.pdf";
				saveFile(policeFile, policeFilePath);
			}

			// Save Profile Pic
			if (!profilePic.isEmpty()) {
				String profilePicPath = directoryPath + profilePic.getOriginalFilename();
				saveFile(profilePic, profilePicPath);
			}

			// Return success message
			return "success";

		} catch (IOException e) {
			e.printStackTrace();
			return "failed";
		}
	}

	private String uploadRenewAdditionalDocuments(List<MultipartFile> additionalFiles, List<String> documentTypes,
			String userId, String gatePassId) {
		// Create directory path
		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Ensure the directory exists, if not create it
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			for (int i = 0; i < additionalFiles.size(); i++) {
				MultipartFile file = additionalFiles.get(i);
				String docType = documentTypes.get(i);

				// Create a filename based on the document type
				String fileName = docType + "V.pdf"; // or any other format you prefer
				String filePath = directoryPath + fileName;

				// Save the file
				if (!file.isEmpty()) {
					saveFile(file, filePath);
				}
			}

			return "success";

		} catch (IOException e) {
			log.error("Failed to save additional documents: ", e);
			return "failed";
		}
	}

	public String getVerhoeffConfig() {
		return QueryFileWatcher.getQuery("VERHOEFF_CONFIG");
	}

	@RequestMapping(value = "/checkAadharExistsCreation", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, String> checkAadharExistsCreation(@RequestParam("aadharNumber") String aadharNumber,
			@RequestParam(value = "gatePassId", required = false) String gatePassId,
			@RequestParam(value = "transactionId", required = false) String transactionId) {

		Map<String, String> result = new HashMap<>(); // ✅ Declare FIRST
		
	    // Default: Police Verification Certificate is mandatory.
	    result.put("reOnboarding", "false");
	    result.put("pvcmandatory", "true");
	    
		AadharCheckDto dto = workmenService.checkAadharUniqueness(aadharNumber, gatePassId, transactionId);

		String status = null;

		// ✅ 1. UNIQUE CHECK + VERHOEFF VALIDATION
		if (dto.getStatus() != null && dto.getStatus().contains("Unique")) {

			String config = this.getVerhoeffConfig();

			if ("yes".equalsIgnoreCase(config)) {
				boolean valid = VerhoeffAlgorithm.validateVerhoeff(aadharNumber);

				if (!valid) {
					status = "Invalid";
				}
			}
		}

		String dbStatus = dto.getStatus();
		String gatePassIds = dto.getGatePassIds();
		String gatepassType = dto.getGatepassType();

		if (gatepassType != null && !gatepassType.isBlank()) {
		    gatepassType = gatepassType.trim().substring(0, 1).toUpperCase()
		            + gatepassType.trim().substring(1).toLowerCase();
		} else {
		    gatepassType = "";
		}
		// 2. AADHAR ALREADY EXISTS CASE
		if (dbStatus != null &&
		        !(dbStatus.equalsIgnoreCase("Unique") ||
		          dbStatus.equalsIgnoreCase("Invalid"))) {

		    status = "Aadhar already exists";

		    if (gatePassIds != null && !gatePassIds.isBlank()) {

		        status += " with GatePassId(s): " + gatePassIds;

		        if (!gatepassType.isBlank()) {
		            status += " as " + gatepassType;
		        }
		    }

		    result.put("status", status);
		    return result;
		}
		// ✅ 3. INVALID CASE
		if ("Invalid".equalsIgnoreCase(status)) {
			result.put("status", status);
			return result; // 🔥 STOP here
		}

		// ✅ 4. FETCH DATA FROM DB
		Map<String, Object> workmenData = workmenService.getWorkmenDetailsByAadhar(aadharNumber);

		if (workmenData != null && !workmenData.isEmpty()) {

			result.put("status", "FOUND");
			result.put("reOnboarding", "true");
			
			Object policeDateValue =workmenData.get("policeverificationDate");

	        // Default to mandatory if the saved date is missing or invalid.
	        boolean pvcMandatory = true;

	        LocalDate savedPoliceDate = toLocalDate(policeDateValue);

	        if (savedPoliceDate != null) {
	            LocalDate today = LocalDate.now();
	            LocalDate sixMonthsAgo = today.minusMonths(6);

	            // Optional when the saved date is within the last six months.
	            // Mandatory when it is older than six months.
	            pvcMandatory = savedPoliceDate.isBefore(sixMonthsAgo);
	            System.out.println(pvcMandatory);
	        }

	        result.put("pvcmandatory",String.valueOf(pvcMandatory));
	        
			result.put("firstName", String.valueOf(workmenData.get("FirstName")));
			result.put("lastName", String.valueOf(workmenData.get("LastName")));
			result.put("relativeName", String.valueOf(workmenData.get("RelativeName")));
			result.put("dob", String.valueOf(workmenData.get("DOB")));
			result.put("gender", String.valueOf(workmenData.get("Gender")));
			result.put("mobileNumber", String.valueOf(workmenData.get("MobileNumber")));
			result.put("maritalStatus", String.valueOf(workmenData.get("MaritalStatus")));
			result.put("disability", String.valueOf(workmenData.get("disability")));
			result.put("workmenType", String.valueOf(workmenData.get("WorkmenType")));
			result.put("address", String.valueOf(workmenData.get("Address")));
			result.put("policeVerificationDate", String.valueOf(workmenData.get("policeverificationDate")));

		}
//        else {
//            result.put("status", "No Data Found");
//        }

		return result;
	}

	// projectOnboardingList
	@GetMapping("/projectOnboardingList")
	public String projectOnboardingList(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(), "/contractworkmen/projectOnboardingList");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);

		return "contractWorkmen/projectOnboardingList";
	}

	@GetMapping("/projectOnboardingCreation")
	public String projectOnboardingCreation(HttpServletRequest request, HttpServletResponse response) {

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into projectOnboardingCreation" + user.getUserId());

		String transactionId = workmenService.generateTransactionId();
		request.setAttribute("transactionId", transactionId);

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);

		List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout", "ZONE", "Zone", "WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});
		return "contractWorkmen/projectOnboarding";
	}

	public String uploadCancelReasoningDocuments(MultipartFile exitFile, MultipartFile fnfFile,
			MultipartFile feedbackFile, MultipartFile rateManagerFile, MultipartFile locFile, String userId,
			String gatePassId) {

		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Create directory if not exists
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			// Save Exit Letter
			if (exitFile != null && !exitFile.isEmpty()) {
				String ext = getExtension(exitFile);
				String exitFilePath = directoryPath + "exitletter" + ext;
				saveFile(exitFile, exitFilePath);
			}

			// Save FNF
			if (fnfFile != null && !fnfFile.isEmpty()) {
				String ext = getExtension(fnfFile);
				String fnfFilePath = directoryPath + "fnf" + ext;
				saveFile(fnfFile, fnfFilePath);
			}

			// Save Feedback
			if (feedbackFile != null && !feedbackFile.isEmpty()) {
				String ext = getExtension(feedbackFile);
				String feedbackFilePath = directoryPath + "feedback" + ext;
				saveFile(feedbackFile, feedbackFilePath);
			}

			// Save Rate Manager
			if (rateManagerFile != null && !rateManagerFile.isEmpty()) {
				String ext = getExtension(rateManagerFile);
				String rateManagerFilePath = directoryPath + "ratemanager" + ext;
				saveFile(rateManagerFile, rateManagerFilePath);
			}

			// Save LOC
			if (locFile != null && !locFile.isEmpty()) {
				String ext = getExtension(locFile);
				String locFilePath = directoryPath + "loc" + ext;
				saveFile(locFile, locFilePath);
			}

			return "success";

		} catch (Exception e) {
			e.printStackTrace();
			return "failed";
		}
	}

	public String getSurePassOCRURL() {
		return QueryFileWatcher.getQuery("OCR_URL");
	}

	public String getOCRToken() {
		return QueryFileWatcher.getQuery("OCR_TOKEN");
	}

	@PostMapping(value = "/aadhaarOCRValidate", consumes = "multipart/form-data")
	public ResponseEntity<?> validateAadhaar(@RequestParam("file") MultipartFile file) {

		try {

			String surepassUrl = getSurePassOCRURL();
			String token = getOCRToken();

			RestTemplate restTemplate = new RestTemplate();

			// Convert MultipartFile → Resource
			ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
				@Override
				public String getFilename() {
					return file.getOriginalFilename();
				}
			};

			MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
			body.add("file", resource);

			// ✅ Detect PDF and add flag
			String fileName = file.getOriginalFilename();
			String contentType = file.getContentType();

			boolean isPdf = (fileName != null && fileName.toLowerCase().endsWith(".pdf"))
					|| (contentType != null && contentType.equalsIgnoreCase("application/pdf"));

			if (isPdf) {
				body.add("use_pdf", "TRUE");
			}

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.MULTIPART_FORM_DATA);
			headers.set("Authorization", token);

			HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

			ResponseEntity<String> response = restTemplate.exchange(surepassUrl, HttpMethod.POST, request,
					String.class);

			log.info("response of ocr: " + response.getBody());
			return ResponseEntity.ok(response.getBody());

		} catch (Exception e) {
			log.error("Error on ocr validation: ", e);
			return ResponseEntity.status(500).body("Error: " + e.getMessage());
		}
	}

	@PostMapping("/bulkApproveGatePass")
	public ResponseEntity<String> bulkApproveGatePass(@RequestBody List<ApproveRejectGatePassDto> dtos) {

		try {

			for (ApproveRejectGatePassDto dto : dtos) {
				workmenService.approveRejectGatePass(dto);
			}

			return ResponseEntity.ok("Bulk approval completed successfully");

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Bulk approval failed: " + e.getMessage());
		}
	}

	@PostMapping("/createBulkApproveGatePass")
	public ResponseEntity<Map<String, Object>> createBulkApproveGatePass(
			@RequestBody List<ApproveRejectGatePassDto> dtos) {

		Map<String, Object> result = new HashMap<>();
		List<String> successList = new ArrayList<>();
		List<String> errorList = new ArrayList<>();

		for (ApproveRejectGatePassDto dto : dtos) {
			try {
				String response = workmenService.approveRejectGatePass(dto);

				// 👉 Assume service returns message like "SUCCESS" or "LL exceeded"
				if ("GatePass approved/rejected successfully".equalsIgnoreCase(response)) {
					successList.add("TransactionId " + dto.getTransactionId() + " approved");
				} else {
					errorList.add("TransactionId " + dto.getTransactionId() + " : " + response);
				}

			} catch (Exception e) {
				errorList.add("TransactionId " + dto.getTransactionId() + " : " + e.getMessage());
			}
		}

		result.put("successList", successList);
		result.put("errorList", errorList);

		return ResponseEntity.ok(result);
	}

	@GetMapping("/getMinimumWageDetails")
	@ResponseBody
	public Map<String, Object> getMinimumWageDetails(@RequestParam("principalEmployer") String principalEmployer,
			@RequestParam("zone") String zone, @RequestParam("skill") String skill) {

		Map<String, Object> result = new HashMap<>();

		String stateId = workmenService.getStateOnPrincipalEmployer(principalEmployer);

		Map<String, Object> wageData = workmenService.getMinimumWage(principalEmployer, stateId, zone, skill);

		if (wageData != null) {
			result.put("basic", wageData.get("basic"));
			result.put("da", wageData.get("da"));
			result.put("otherAllowance", wageData.get("otherAllowance"));
		}

		return result;
	}

	public String uploadReasoningDocuments(MultipartFile attachmentOfReference, String userId, String gatePassId) {

		String directoryPath = ROOT_DIRECTORY + userId + "/" + gatePassId + "/";

		try {
			// Create directory if not exists
			Path path = Paths.get(directoryPath);
			if (!Files.exists(path)) {
				Files.createDirectories(path);
			}

			// Save Exit Letter
			if (attachmentOfReference != null && !attachmentOfReference.isEmpty()) {
				String ext = getExtension(attachmentOfReference);
				String attachmentOfReferenceFilePath = directoryPath + "attachmentOfReference" + ext;
				saveFile(attachmentOfReference, attachmentOfReferenceFilePath);
			}

			return "success";

		} catch (Exception e) {
			e.printStackTrace();
			return "failed";
		}
	}

	@GetMapping("/getAllZonesBasedOnUnitId")
	public ResponseEntity<Set<Zone>> getAllZonesBasedOnUnitId(@RequestParam("unitId") String unitId) {
		log.info("Entered into getAllZonesBasedOnUnitId for unitId:" + unitId);
		try {
			List<Zone> zones = workmenService.getAllZonesBasedOnPE(unitId);
			Set<Zone> zoneSet = new HashSet<>(zones);
			if (zones.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}
			return new ResponseEntity<>(zoneSet, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error fetching trades: ", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}

	}

	public Map<String, String> getUploadedFiles(String transactionId, String userId) {

		String folderPath = ROOT_DIRECTORY + userId + File.separator + transactionId + File.separator;
		File folder = new File(folderPath);

		Map<String, String> fileMap = new HashMap<>();

		// Your file types
		String[] types = { "aadhar", "profile", "police", "bank", "appointment", "bank", "training", "other", "id2",
				"medical", "education", "form11" };

		// Initialize empty
		for (String type : types) {
			fileMap.put(type, null);
		}

		if (folder.exists() && folder.isDirectory()) {

			File[] files = folder.listFiles();

			if (files != null) {
				for (File file : files) {

					String fileName = file.getName().toLowerCase();

					for (String type : types) {

						// since you save like aadhar.jpeg
						if (fileName.startsWith(type + ".")) {
							fileMap.put(type, file.getName());
							break;
						}
					}
				}
			}
		}

		return fileMap;
	}

	private void deleteExistingFile(String directoryPath, String fileType) {
		File folder = new File(directoryPath);

		if (folder.exists() && folder.isDirectory()) {
			File[] files = folder.listFiles();

			if (files != null) {
				for (File file : files) {
					if (file.getName().toLowerCase().startsWith(fileType.toLowerCase() + ".")) {
						file.delete(); // 🔥 DELETE OLD FILE
					}
				}
			}
		}
	}

	@GetMapping("/getProfileImage")
	public ResponseEntity<byte[]> getProfileImage(@RequestParam("userId") String userId,
			@RequestParam("transactionId") String transactionId, @RequestParam("fileName") String fileName) {

		try {
			String directoryPath = ROOT_DIRECTORY + userId + "/" + transactionId + "/";

			File file = new File(directoryPath + fileName);

			// 🔴 DEBUG (very important)
			System.out.println("Fetching file from: " + file.getAbsolutePath());

			if (!file.exists()) {
				System.out.println("❌ File NOT found!");
				return ResponseEntity.notFound().build();
			}

			byte[] imageBytes = Files.readAllBytes(file.toPath());

			// ✅ Detect content type
			String contentType = Files.probeContentType(file.toPath());
			if (contentType == null) {
				contentType = "image/jpeg";
			}

			return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, contentType).body(imageBytes);

		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.internalServerError().build();
		}
	}

	@PostMapping("/checkSameDayAction")
	@ResponseBody
	public ResponseEntity<Boolean> checkSameDayAction(@RequestParam("gatePassId") String gatePassId,
			@RequestParam("gatePassTypeId") Long gatePassTypeId) {

		boolean isDoneToday = workmenService.isActionDoneToday(gatePassId, gatePassTypeId);

		return ResponseEntity.ok(isDoneToday);
	}

	@GetMapping("/fullTimeContractorOnboardingList")
	public String fullTimeContractorOnboardingList(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		request.setAttribute("userId", user.getUserId());
		request.setAttribute("roleId", user.getRoleId());
		request.setAttribute("roleName", user.getRoleName());

		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());

		List<PrincipalEmployer> listDto = new ArrayList<PrincipalEmployer>();
		CMSRoleRights rr = new CMSRoleRights();
		rr = commonService.hasPageActionPermissionForRole(user.getRoleId(),
				"/contractworkmen/fullTimeContractorOnboardingList");
		listDto = peService.getAllPrincipalEmployer(user.getUserAccount());
		request.setAttribute("UserPermission", rr);
		request.setAttribute("principalEmployers", peList);
		// request.setAttribute("Dept", departments);

		return "contractWorkmen/fullTimeContractorOBList";
	}

	@GetMapping("/fullTimeContractorGatepass")
	public String fullTimeContractorGatepass(HttpServletRequest request, HttpServletResponse response) {

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into addQuickOBForm" + user.getUserId());

		String transactionId = workmenService.generateTransactionId();
		request.setAttribute("transactionId", transactionId);
		// workmenService.createDraftGatepass(transactionId,String.valueOf(user.getUserId()));
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);
		// Eic
		// List<MasterUser> eicList =
		// workmenService.getAllEicManager(user.getUserAccount());
		// request.setAttribute("EIC", eicList);
		// Get All GeneralMaster
		List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics",
				// "WAGECATEGORY", "WageCategory",
				// "BONUSPAYOUT", "BonusPayout",
				// "ZONE", "Zone",
				"WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});

		return "contractWorkmen/fullTimeContractorOB";
	}

	@PostMapping("/saveFullTimeContractorGatePass")
	@ResponseBody
	public ResponseEntity<String> saveFullTimeContractorGatePass(@RequestParam("jsonData") String jsonData,
			@RequestParam(value = "aadharFile", required = false) MultipartFile aadharFile,
			@RequestParam(value = "policeFile", required = false) MultipartFile policeFile,
			@RequestParam(value = "profilePic", required = false) MultipartFile profilePic,
			@RequestParam(value = "appointmentFile", required = false) MultipartFile appointmentFile,
			@RequestParam(value = "additionalFiles", required = false) List<MultipartFile> additionalFiles,
			@RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
			HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);

		String transactionId = null;
		GatePassMain gatePassMain;

		try {
			// Convert the JSON string back to the GatePassMain object
			ObjectMapper objectMapper = new ObjectMapper();
			gatePassMain = objectMapper.readValue(jsonData, GatePassMain.class);
			// GatePassMain existing =
			// workmenService.getIndividualContractWorkmenDraftDetails(gatePassMain.getTransactionId());
			// Log the received GatePassMain object
			log.info("Received GatePassMain: {}", gatePassMain);

			gatePassMain.setCreatedBy(String.valueOf(user.getUserId()));
			gatePassMain.setAadharDocName((aadharFile != null && !aadharFile.isEmpty()) ? "aadhar" : "");
			gatePassMain.setPoliceVerificationDocName((policeFile != null && !policeFile.isEmpty()) ? "police" : "");
			gatePassMain.setAppointmentDocName(
					(appointmentFile != null && !appointmentFile.isEmpty()) ? "appointment" : "");

			// ✅ PROFILE (ORIGINAL FILENAME)
			if (profilePic != null && !profilePic.isEmpty()) {
				gatePassMain.setPhotoName(profilePic.getOriginalFilename());
			} else {
				gatePassMain.setPhotoName("");
			}
			// Mapping document types to their corresponding setter methods
			Map<String, Consumer<String>> docTypeSetterMap = new HashMap<>();
			docTypeSetterMap.put("Bank", gatePassMain::setBankDocName);
			docTypeSetterMap.put("Id2", gatePassMain::setIdProof2DocName);
			docTypeSetterMap.put("Other", gatePassMain::setOtherDocName);
			docTypeSetterMap.put("Medical", gatePassMain::setMedicalDocName);
			docTypeSetterMap.put("Education", gatePassMain::setEducationDocName);
			docTypeSetterMap.put("Training", gatePassMain::setTrainingDocName);
			docTypeSetterMap.put("Form11", gatePassMain::setForm11DocName);
			Map<String, Consumer<String>> setterMap = new HashMap<>();
			setterMap.put("bank", gatePassMain::setBankDocName);
			setterMap.put("id2", gatePassMain::setIdProof2DocName);
			setterMap.put("other", gatePassMain::setOtherDocName);
			setterMap.put("medical", gatePassMain::setMedicalDocName);
			setterMap.put("education", gatePassMain::setEducationDocName);
			setterMap.put("training", gatePassMain::setTrainingDocName);
			setterMap.put("form11", gatePassMain::setForm11DocName);

			if (additionalFiles != null && documentTypes != null && additionalFiles.size() == documentTypes.size()) {

				for (int i = 0; i < additionalFiles.size(); i++) {

					MultipartFile file = additionalFiles.get(i);

					String docType = documentTypes.get(i).toLowerCase();

					if (file != null && !file.isEmpty()) {

						Consumer<String> setter = setterMap.get(docType);

						if (setter != null) {
							setter.accept(docType);
						}
					}
				}
			}

			// DETERMINE ISMW FROM ADDRESS PINCODE AND PE STATE
			String address = gatePassMain.getAddress();
			String unitId = gatePassMain.getUnitId();
			String ismw = workmenService.determineISMW(address, unitId);
			gatePassMain.setIsmw(ismw);
			log.info("ISMW calculated successfully. UnitId={}, Address={}, ISMW={}", unitId, address, ismw);

			transactionId = workmenService.saveFullTimeContractorGatePass(gatePassMain);

			if (transactionId != null) {
				if (transactionId.contains("mandatory") || transactionId.contains("exceeded")
						|| transactionId.contains("Blocked") || transactionId.contains("Migrant")) {
					return new ResponseEntity<>(transactionId, HttpStatus.BAD_REQUEST);
				}
				// String
				// oldTransactionId=workmenDao.getTransactionIdByGatePassId(gatePassMain.getGatePassId());
				if (aadharFile != null && !aadharFile.isEmpty() || policeFile != null && !policeFile.isEmpty()
						|| appointmentFile != null && !appointmentFile.isEmpty()) {
					uploadFullTimeContractorDocuments(aadharFile, policeFile, profilePic, appointmentFile,
							String.valueOf(user.getUserId()), transactionId);
				}
				// Upload additional files
				if (additionalFiles != null && documentTypes != null) {
					uploadFullTimeContractorAdditionalDocuments(additionalFiles, documentTypes,
							String.valueOf(user.getUserId()), transactionId);
				}
				return new ResponseEntity<>("contractWorkmen/fullTimeContractorOnboardingList", HttpStatus.OK);
			}
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);

		} catch (Exception e) {
			log.error("Error saving data: ", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error saving data: " + e.getMessage());
		}
	}

	@PostMapping("/getFullTimeContractorgatePassListingDetails")
	public ResponseEntity<List<GatePassListingDto>> getFullTimeContractorgatePassListingDetails(
			@RequestParam(value = "principalEmployerId", required = false) String principalEmployerId,
			@RequestParam(value = "deptId", required = false) String deptId,
			@RequestParam(value = "businessType", required = false) String businessType,
			@RequestParam(value = "type", required = false) String type, HttpServletRequest request,
			HttpServletResponse response) {

		try {
			HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
			MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
			if (deptId == null || deptId.trim().isEmpty() || deptId.equalsIgnoreCase("Select Department")) {
				deptId = null;
			}
			List<GatePassListingDto> listDto = new ArrayList<GatePassListingDto>();
			List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());

			Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
					.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));

			List<PersonOrgLevel> contList = groupedByLevelDef.getOrDefault("Contractor", new ArrayList<>());
			if (user.getRoleName().toUpperCase().equals(UserRole.CONTRACTORSUPERVISOR.getName())) {
				if ("fulltimecontractor".equals(type)) {
					listDto = workmenService.getFullTimeContGatePassListingDetails(principalEmployerId, deptId,
							String.valueOf(user.getUserId()), GatePassType.FULLTIMECONTRACTOR.getStatus(), type,
							contList);
				}
			}
			if (listDto.isEmpty()) {
				return new ResponseEntity<>(HttpStatus.NO_CONTENT);
			}

			return new ResponseEntity<>(listDto, HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/viewFullTimeContractor/{transactionId}")
	public String viewFullTimeIndividualContractWorkmenDetails(@PathVariable("transactionId") String transactionId,
			HttpServletRequest request, HttpServletResponse response) {
		log.info("Entered into viewFullTimeIndividualContractWorkmenDetails: " + transactionId);
		GatePassMain gatePassMainObj = null;
		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		try {
			gatePassMainObj = workmenService.getFullTimeIndividualContractWorkmenDetails(transactionId);
			request.setAttribute("GatePassObj", gatePassMainObj);

			if (null != gatePassMainObj.getPhotoName()) {
				String profilePicFilePath = "/imageinline/" + user.getUserId() + "/" + transactionId + "/"
						+ gatePassMainObj.getPhotoName();
				request.setAttribute("imagePath", profilePicFilePath);
			}

			// Get All GeneralMaster
			List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMasterForGatePass(gatePassMainObj);
			for (CmsGeneralMaster generalMaster : gmList) {
				String gmType = generalMaster.getGmType();
				if ("GENDER".equals(gmType)) {
					gatePassMainObj.setGender(generalMaster.getGmName());
				} else if ("BLOODGROUP".equals(gmType)) {
					gatePassMainObj.setBloodGroup(generalMaster.getGmName());
				} else if ("ACADEMICS".equals(gmType)) {
					gatePassMainObj.setAcademic(generalMaster.getGmName());
				} else if ("ACCESSAREA".equals(gmType)) {
					gatePassMainObj.setAccessArea(generalMaster.getGmName());
				} else if ("DEPARTMENT".equals(gmType)) {
					gatePassMainObj.setDepartment(generalMaster.getGmName());
				} else if ("AREA".equals(gmType)) {
					gatePassMainObj.setSubdepartment(generalMaster.getGmName());
				} else if ("WORKMENTYPE".equals(gmType)) {
					gatePassMainObj.setWorkmenType(generalMaster.getGmName());
				}
			}
			List<CmsGeneralMaster> gmLists = workmenService.getAllGeneralMaster();

			// Grouping the CmsGeneralMaster objects by gmType
			Map<String, List<CmsGeneralMaster>> groupedByGmType = gmLists.stream()
					.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

			// Define the types and their corresponding request attribute names
			Map<String, String> attributeMapping = Map.of("ONBOARDINGDOCTYPE", "onboardingDocType");

			// Iterate over the attribute mappings and set the request attributes
			// dynamically
			attributeMapping.forEach((type, attributeName) -> {
				List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
				request.setAttribute(attributeName, gmList1);
			});

		} catch (Exception e) {
			log.error("Error getting workmen details ", e);
		}
		log.info("Exiting from viewFullTimeIndividualContractWorkmenDetails: " + transactionId);

		return "contractWorkmen/fullTimeContractorOnboardingView";
	}

	@GetMapping("/checkPincodeExists")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> checkPincode(@RequestParam("pincode") String pincode) {

		Map<String, Object> response = new HashMap<>();
		try {
			String state = workmenService.getStateByPincode(pincode);
			if (state != null && !state.trim().isEmpty()) {
				response.put("state", state);
				return ResponseEntity.ok(response);
			} else {
				response.put("state", null);
				return ResponseEntity.ok(response);
			}
		} catch (Exception e) {
			log.error("Error while checking pincode: {}", pincode, e);
			response.put("state", null);
			return ResponseEntity.ok(response);
		}
	}

	@GetMapping("/getMedicalCheckupRequirement")
	@ResponseBody
	public ResponseEntity<Map<String, String>> getMedicalCheckupRequirement(@RequestParam String principalEmployerId,
			@RequestParam String tradeId, @RequestParam String skillId) {

		Map<String, String> response = new HashMap<>();

		try {
			String medicalCheckup = workmenService.getMedicalCheckupRequirement(principalEmployerId, tradeId, skillId);

			response.put("medicalCheckup", medicalCheckup == null ? "" : medicalCheckup.trim());

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			// Log the exception using your application's existing logger.
			response.put("medicalCheckup", "");
			response.put("message", "Unable to fetch medical requirement.");

			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
		}
	}
	
	private LocalDate toLocalDate(Object value) {

	    if (value == null) {
	        return null;
	    }

	    if (value instanceof LocalDate) {
	        return (LocalDate) value;
	    }

	    if (value instanceof java.sql.Timestamp) {
	        return ((java.sql.Timestamp) value).toLocalDateTime().toLocalDate();
	    }

	    if (value instanceof java.sql.Date) {
	        return ((java.sql.Date) value).toLocalDate();
	    }

	    if (value instanceof LocalDateTime) {
	        return ((LocalDateTime) value).toLocalDate();
	    }

	    if (value instanceof Date) {
	        return ((Date) value).toInstant()
	                .atZone(java.time.ZoneId.systemDefault())
	                .toLocalDate();
	    }

	    String dateText = value.toString().trim();

	    if (dateText.isEmpty()) {
	        return null;
	    }

	    // Try common database and UI date formats.
	    DateTimeFormatter[] formatters = {
	        DateTimeFormatter.ISO_LOCAL_DATE,
	        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
	        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
	        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
	        DateTimeFormatter.ISO_LOCAL_DATE_TIME
	    };

	    for (DateTimeFormatter formatter : formatters) {
	        try {
	            if (formatter == DateTimeFormatter.ISO_LOCAL_DATE_TIME) {
	                return LocalDateTime.parse(dateText, formatter).toLocalDate();
	            }

	            if ("yyyy-MM-dd HH:mm:ss".equals(formatter.toString())) {
	                return LocalDateTime.parse(dateText, formatter).toLocalDate();
	            }

	            return LocalDate.parse(dateText, formatter);

	        } catch (DateTimeParseException ex) {
	            // Try the next supported format.
	        }
	    }

	    // Handle timestamp strings containing a date and time.
	    try {
	        return LocalDateTime.parse(
	                dateText.replace(' ', 'T')).toLocalDate();
	    } catch (DateTimeParseException ex) {
	        return null;
	    }
	}
	@GetMapping("/selfRegisrtationOB")
	public String selfRegistrationCreateGatePass(HttpServletRequest request, HttpServletResponse response) {

		HttpSession session = request.getSession(false); // Use `false` to avoid creating a new session
		MasterUser user = (MasterUser) (session != null ? session.getAttribute("loginuser") : null);
		log.info("Entered into addQuickOBForm" + user.getUserId());

		String transactionId = workmenService.generateTransactionId();
		request.setAttribute("transactionId", transactionId);
		// workmenService.createDraftGatepass(transactionId,String.valueOf(user.getUserId()));
		List<PersonOrgLevel> orgLevel = commonService.getPersonOrgLevelDetails(user.getUserAccount());
		Map<String, List<PersonOrgLevel>> groupedByLevelDef = orgLevel.stream()
				.collect(Collectors.groupingBy(PersonOrgLevel::getLevelDef));
		List<PersonOrgLevel> peList = groupedByLevelDef.getOrDefault("Principal Employer", new ArrayList<>());
		// List<PersonOrgLevel> departments = groupedByLevelDef.getOrDefault("Dept", new
		// ArrayList<>());
		// List<PersonOrgLevel> subdepartments = groupedByLevelDef.getOrDefault("Area",
		// new ArrayList<>());
		//request.setAttribute("PrincipalEmployer", peList);
		// request.setAttribute("Dept", departments);
		// request.setAttribute("Subdept", subdepartments);

		// Skills
		// List<Skill> skillList = workmenService.getAllSkill();
		// request.setAttribute("Skills", skillList);
		// Eic
		// List<MasterUser> eicList =
		// workmenService.getAllEicManager(user.getUserAccount());
		// request.setAttribute("EIC", eicList);
		// Get All GeneralMaster
		List<CmsGeneralMaster> gmList = workmenService.getAllGeneralMaster();

		// Grouping the CmsGeneralMaster objects by gmType
		Map<String, List<CmsGeneralMaster>> groupedByGmType = gmList.stream()
				.collect(Collectors.groupingBy(CmsGeneralMaster::getGmType));

		// Define the types and their corresponding request attribute names
		Map<String, String> attributeMapping = Map.of("GENDER", "GenderOptions", "BLOODGROUP", "BloodGroup",
				"ACCESSAREA", "AccessArea", "ACADEMICS", "Academics", "WAGECATEGORY", "WageCategory", "BONUSPAYOUT",
				"BonusPayout",
				// "ZONE", "Zone",
				"WORKMENTYPE", "WorkmenType", "PROFICIENCY", "Proficiency");

		// Iterate over the attribute mappings and set the request attributes
		// dynamically
		attributeMapping.forEach((type, attributeName) -> {
			List<CmsGeneralMaster> gmList1 = groupedByGmType.getOrDefault(type, new ArrayList<>());
			request.setAttribute(attributeName, gmList1);
		});

		return "contractWorkmen/selfRegistrationOnboarding";
	}
}