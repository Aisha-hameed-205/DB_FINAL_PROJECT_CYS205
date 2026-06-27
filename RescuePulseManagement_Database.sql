
USE RescuePulseManagement;

CREATE TABLE Users(
UserID INT PRIMARY KEY AUTO_INCREMENT,
FullName VARCHAR(100), Email VARCHAR(100) UNIQUE, Password VARCHAR(100),
Role VARCHAR(30), Phone VARCHAR(20), Status VARCHAR(20), CreatedAt DATE);

CREATE TABLE Locations(
LocationID INT PRIMARY KEY AUTO_INCREMENT,
AreaName VARCHAR(100), City VARCHAR(50), Province VARCHAR(50),
Latitude DECIMAL(9,6), Longitude DECIMAL(9,6), Landmark VARCHAR(100), ZipCode VARCHAR(10));

CREATE TABLE Hospitals(
HospitalID INT PRIMARY KEY AUTO_INCREMENT,
HospitalName VARCHAR(100), LocationID INT,
Phone VARCHAR(20), Capacity INT, EmergencyWard VARCHAR(20),
Status VARCHAR(20), Email VARCHAR(100),
FOREIGN KEY(LocationID) REFERENCES Locations(LocationID));

CREATE TABLE Patients(
PatientID INT PRIMARY KEY AUTO_INCREMENT,
UserID INT, FullName VARCHAR(100), Age INT, Gender VARCHAR(10),
BloodGroup VARCHAR(5), ContactNo VARCHAR(20), Address VARCHAR(150),
FOREIGN KEY(UserID) REFERENCES Users(UserID));

CREATE TABLE EmergencyRequests(
RequestID INT PRIMARY KEY AUTO_INCREMENT,
PatientID INT, LocationID INT, EmergencyType VARCHAR(50),
PriorityLevel VARCHAR(20), RequestTime DATETIME, Status VARCHAR(20), Notes VARCHAR(150),
FOREIGN KEY(PatientID) REFERENCES Patients(PatientID),
FOREIGN KEY(LocationID) REFERENCES Locations(LocationID));



CREATE TABLE Drivers(
DriverID INT PRIMARY KEY AUTO_INCREMENT,
FullName VARCHAR(100), LicenseNo VARCHAR(50), Phone VARCHAR(20),
ExperienceYears INT, ShiftTime VARCHAR(20), Status VARCHAR(20));


CREATE TABLE Ambulances(
AmbulanceID INT PRIMARY KEY AUTO_INCREMENT,
VehicleNo VARCHAR(20) UNIQUE,
DriverID INT,
HospitalID INT,
CurrentLocation VARCHAR(100),
Status VARCHAR(20) DEFAULT 'Available',
Capacity INT CHECK(Capacity>0),
Model VARCHAR(50),

FOREIGN KEY (DriverID) REFERENCES Drivers(DriverID),
FOREIGN KEY (HospitalID) REFERENCES Hospitals(HospitalID)
);

CREATE TABLE Drones(
DroneID INT PRIMARY KEY AUTO_INCREMENT,
DroneCode VARCHAR(30), Model VARCHAR(50), BatteryLevel INT,
PayloadCapacity DECIMAL(5,2), Status VARCHAR(20), CurrentLocation VARCHAR(100), HospitalID INT);

CREATE TABLE RescueTeams(
TeamID INT PRIMARY KEY AUTO_INCREMENT,
TeamName VARCHAR(50), LeaderName VARCHAR(100), Members INT,
Specialization VARCHAR(50), Phone VARCHAR(20), Status VARCHAR(20), HospitalID INT);

CREATE TABLE FirstAidKits(
KitID INT PRIMARY KEY AUTO_INCREMENT,
KitCode VARCHAR(30), KitType VARCHAR(50), ExpiryDate DATE,
Quantity INT, AssignedDrone INT, Status VARCHAR(20), Supplier VARCHAR(100));

CREATE TABLE Payments(
PaymentID INT PRIMARY KEY AUTO_INCREMENT,
PatientID INT, Amount DECIMAL(10,2), PaymentMethod VARCHAR(30),
PaymentDate DATE, PaymentStatus VARCHAR(20), TransactionID VARCHAR(50), Remarks VARCHAR(100));

CREATE TABLE Notifications(
NotificationID INT PRIMARY KEY AUTO_INCREMENT,
UserID INT, Title VARCHAR(100), Message VARCHAR(200),
SentTime DATETIME, NotificationType VARCHAR(30), IsRead VARCHAR(5), Status VARCHAR(20));

CREATE TABLE Assignments(
AssignmentID INT PRIMARY KEY AUTO_INCREMENT,
RequestID INT, AmbulanceID INT, DroneID INT,
TeamID INT, AssignedTime DATETIME, CompletionTime DATETIME, Status VARCHAR(20));

INSERT INTO Locations(AreaName,City,Province,Latitude,Longitude,Landmark,ZipCode) VALUES
('Satellite Town','Gujranwala','Punjab',32.161,74.188,'Park','52250'),
('Model Town','Lahore','Punjab',31.480,74.323,'Market','54700'),
('DHA','Lahore','Punjab',31.469,74.385,'Phase 6','54810'),
('Cantt','Rawalpindi','Punjab',33.586,73.047,'Mall','46000'),
('Saddar','Karachi','Sindh',24.860,67.001,'Empress','74400');

INSERT INTO Users VALUES
(1,'Ali','ali@mail.com','123','Admin','0300','Active','2026-01-01'),
(2,'Sara','sara@mail.com','123','Operator','0301','Active','2026-01-02'),
(3,'Ahmed','ah@mail.com','123','Doctor','0302','Active','2026-01-03'),
(4,'Ayesha','ay@mail.com','123','Patient','0303','Active','2026-01-04'),
(5,'Usman','us@mail.com','123','Driver','0304','Active','2026-01-05');

INSERT INTO Hospitals
(HospitalID, HospitalName, LocationID, Phone, Capacity, EmergencyWard, Status, Email)
VALUES
(1,'DHQ Hospital Gujranwala',1,'055-9201221',300,'Available','Active','dhqgrw@gmail.com'),
(2,'Jinnah Hospital Lahore',2,'042-99231400',1200,'Available','Active','jinnahlh@gmail.com'),
(3,'Evercare Hospital Lahore',3,'042-111227333',500,'Available','Active','evercare@gmail.com'),
(4,'CMH Rawalpindi',4,'051-9273425',700,'Available','Active','cmhrwp@gmail.com'),
(5,'Civil Hospital Karachi',5,'021-99215740',1000,'Busy','Active','civilkhi@gmail.com');

INSERT INTO Patients
(PatientID, UserID, FullName, Age, Gender, BloodGroup, ContactNo, Address)
VALUES
(1,4,'Ayesha Khan',22,'Female','A+','0311-1234567','Satellite Town, Gujranwala'),
(2,2,'Sara Ahmed',30,'Female','O+','0321-7654321','Model Town, Lahore'),
(3,3,'Ahmed Raza',41,'Male','B+','0333-9988776','DHA Phase 6, Lahore'),
(4,1,'Muhammad Ali',28,'Male','AB+','0300-4455667','Cantt, Rawalpindi'),
(5,5,'Usman Tariq',35,'Male','O-','0345-1239876','Saddar, Karachi');

INSERT INTO EmergencyRequests
(RequestID, PatientID, LocationID, EmergencyType, PriorityLevel, RequestTime, Status, Notes)
VALUES
(1,1,1,'Road Accident','High','2026-06-25 10:15:00','Completed','Multiple injuries'),
(2,2,2,'Heart Attack','Critical','2026-06-25 12:30:00','In Progress','Patient unconscious'),
(3,3,3,'Fire Incident','Medium','2026-06-26 09:45:00','Pending','Smoke inhalation'),
(4,4,4,'Stroke','Critical','2026-06-26 14:20:00','Assigned','Immediate treatment required'),
(5,5,5,'Building Collapse','High','2026-06-27 08:10:00','Pending','Rescue team required');

INSERT INTO Ambulances
(AmbulanceID, VehicleNo, DriverID, HospitalID, CurrentLocation, Status, Capacity, Model)
VALUES
(1,'GRW-101',1,1,'Satellite Town','Available',2,'Toyota HiAce'),
(2,'LHR-205',2,2,'Model Town','On Duty',2,'Toyota HiAce'),
(3,'LHR-310',3,3,'DHA Phase 6','Available',4,'Hyundai Starex'),
(4,'RWP-410',4,4,'Cantt','Maintenance',2,'Toyota HiAce'),
(5,'KHI-501',5,5,'Saddar','On Duty',4,'Hyundai Starex');

INSERT INTO Drivers
(DriverID, FullName, LicenseNo, Phone, ExperienceYears, ShiftTime, Status)
VALUES
(1,'Bilal Ahmed','DL-1001','0301-1111111',8,'Morning','Active'),
(2,'Hamza Tariq','DL-1002','0302-2222222',5,'Evening','Active'),
(3,'Zain Ali','DL-1003','0303-3333333',10,'Night','Active'),
(4,'Farhan Khan','DL-1004','0304-4444444',7,'Morning','Inactive'),
(5,'Usman Javed','DL-1005','0305-5555555',6,'Evening','Active');

INSERT INTO Drones
(DroneID, DroneCode, Model, BatteryLevel, PayloadCapacity, Status, CurrentLocation, HospitalID)
VALUES
(1,'DRN-001','DJI Matrice 350',95,5.50,'Available','DHQ Hospital Gujranwala',1),
(2,'DRN-002','DJI FlyCart 30',82,8.00,'On Mission','Jinnah Hospital Lahore',2),
(3,'DRN-003','Wingcopter 198',76,4.50,'Charging','Evercare Hospital Lahore',3),
(4,'DRN-004','Zipline P2',100,3.00,'Available','CMH Rawalpindi',4),
(5,'DRN-005','DJI Matrice 300',68,6.00,'Maintenance','Civil Hospital Karachi',5);


INSERT INTO RescueTeams
(TeamID, TeamName, LeaderName, Members, Specialization, Phone, Status, HospitalID)
VALUES
(1,'Alpha Rescue','Captain Bilal',8,'Road Accidents','0300-1112233','Available',1),
(2,'Bravo Medical','Dr. Hamza',10,'Medical Emergency','0301-2223344','On Duty',2),
(3,'Fire Response','Captain Ahsan',12,'Fire Rescue','0302-3334455','Available',3),
(4,'Rapid Rescue','Ali Raza',9,'Disaster Response','0303-4445566','Busy',4),
(5,'Life Savers','Dr. Hassan',11,'Critical Care','0304-5556677','Available',5);


INSERT INTO FirstAidKits
(KitID, KitCode, KitType, ExpiryDate, Quantity, AssignedDrone, Status, Supplier)
VALUES
(1,'KIT-101','Trauma Kit','2028-05-20',25,1,'Available','Medicare Pvt Ltd'),
(2,'KIT-102','Burn Kit','2027-11-15',18,2,'Available','HealthCare Suppliers'),
(3,'KIT-103','Cardiac Kit','2028-02-10',15,3,'In Use','Life Medical'),
(4,'KIT-104','General First Aid','2027-09-18',30,4,'Available','SafeMed Pakistan'),
(5,'KIT-105','Emergency Kit','2028-07-30',20,5,'Available','Rescue Supplies Ltd');


INSERT INTO Payments
(PaymentID, PatientID, Amount, PaymentMethod, PaymentDate, PaymentStatus, TransactionID, Remarks)
VALUES
(1,1,2500.00,'Cash','2026-06-25','Paid','TXN1001','Emergency treatment'),
(2,2,7800.00,'Credit Card','2026-06-25','Paid','TXN1002','ICU charges'),
(3,3,4200.00,'JazzCash','2026-06-26','Pending','TXN1003','Awaiting confirmation'),
(4,4,5600.00,'EasyPaisa','2026-06-26','Paid','TXN1004','Stroke treatment'),
(5,5,9000.00,'Bank Transfer','2026-06-27','Paid','TXN1005','Rescue operation');


INSERT INTO Notifications
(NotificationID, UserID, Title, Message, SentTime, NotificationType, IsRead, Status)
VALUES
(1,1,'Emergency Alert','New emergency request received.','2026-06-25 10:16:00','Alert','Yes','Sent'),
(2,2,'Ambulance Assigned','Ambulance has been dispatched.','2026-06-25 12:31:00','Update','No','Sent'),
(3,3,'Drone Activated','Medical drone dispatched successfully.','2026-06-26 09:47:00','Information','Yes','Sent'),
(4,4,'Payment Received','Your payment has been confirmed.','2026-06-26 03:10:00','Payment','No','Sent'),
(5,5,'Mission Completed','Emergency request completed successfully.','2026-06-27 09:15:00','Completion','Yes','Sent');


INSERT INTO Assignments
(AssignmentID, RequestID, AmbulanceID, DroneID, TeamID, AssignedTime, CompletionTime, Status)
VALUES
(1,1,1,1,1,'2026-06-25 10:18:00','2026-06-25 11:05:00','Completed'),
(2,2,2,2,2,'2026-06-25 12:35:00',NULL,'In Progress'),
(3,3,3,3,3,'2026-06-26 09:50:00',NULL,'Assigned'),
(4,4,4,4,4,'2026-06-26 02:25:00',NULL,'On Going'),
(5,5,5,5,5,'2026-06-27 08:15:00',NULL,'Pending');
