CREATE DATABASE RescuePulseDB;
USE RescuePulseDB;
CREATE TABLE Users(
    UserID INT AUTO_INCREMENT PRIMARY KEY,
    FullName VARCHAR(100) NOT NULL,
    Email VARCHAR(100) UNIQUE NOT NULL,
    Password VARCHAR(100) NOT NULL,
    Role ENUM('Admin','Patient','Operator') NOT NULL
);
CREATE TABLE Patients(
    PatientID INT AUTO_INCREMENT PRIMARY KEY,
    UserID INT UNIQUE,
    Age INT CHECK(Age > 0),
    Gender ENUM('Male','Female'),
    ContactNo VARCHAR(20),
    FOREIGN KEY(UserID)
    REFERENCES Users(UserID)
);
CREATE TABLE Hospitals(
    HospitalID INT AUTO_INCREMENT PRIMARY KEY,
    HospitalName VARCHAR(100) NOT NULL,
    Address VARCHAR(200),
    ContactNo VARCHAR(20)
);
CREATE TABLE Drivers(
    DriverID INT AUTO_INCREMENT PRIMARY KEY,
    DriverName VARCHAR(100),
    LicenseNumber VARCHAR(50) UNIQUE,
    ContactNo VARCHAR(20)
);
CREATE TABLE Ambulances(
    AmbulanceID INT AUTO_INCREMENT PRIMARY KEY,
    VehicleNumber VARCHAR(50) UNIQUE,
    Status ENUM('Available','Busy','Maintenance'),
    DriverID INT,
    FOREIGN KEY(DriverID)
    REFERENCES Drivers(DriverID)
);
CREATE TABLE Drones(
    DroneID INT AUTO_INCREMENT PRIMARY KEY,
    DroneModel VARCHAR(100),
    BatteryLevel INT,
    Status ENUM('Available','Busy','Charging')
);
CREATE TABLE FirstAidKits(
    KitID INT AUTO_INCREMENT PRIMARY KEY,
    KitName VARCHAR(100),
    Quantity INT DEFAULT 0
);
CREATE TABLE DroneAssignments(
    AssignmentID INT AUTO_INCREMENT PRIMARY KEY,
    DroneID INT,
    KitID INT,
    FOREIGN KEY(DroneID)
    REFERENCES Drones(DroneID),
    FOREIGN KEY(KitID)
    REFERENCES FirstAidKits(KitID)
);
CREATE TABLE RescueTeams(
    TeamID INT AUTO_INCREMENT PRIMARY KEY,
    TeamName VARCHAR(100),
    MembersCount INT
);
CREATE TABLE Locations(
    LocationID INT AUTO_INCREMENT PRIMARY KEY,
    Latitude DECIMAL(10,6),
    Longitude DECIMAL(10,6),
    AreaName VARCHAR(100)
);
CREATE TABLE EmergencyRequests(
    RequestID INT AUTO_INCREMENT PRIMARY KEY,
    PatientID INT,
    LocationID INT,
    EmergencyType VARCHAR(100),
    SeverityLevel ENUM('Low','Medium','High','Critical'),
    RequestDate DATETIME DEFAULT CURRENT_TIMESTAMP,
    Status ENUM('Pending','Assigned','Completed'),
    FOREIGN KEY(PatientID)
    REFERENCES Patients(PatientID),
    FOREIGN KEY(LocationID)
    REFERENCES Locations(LocationID)
);
CREATE TABLE AmbulanceAssignments(
    AssignmentID INT AUTO_INCREMENT PRIMARY KEY,
    RequestID INT,
    AmbulanceID INT,

    FOREIGN KEY(RequestID)
    REFERENCES EmergencyRequests(RequestID),

    FOREIGN KEY(AmbulanceID)
    REFERENCES Ambulances(AmbulanceID)
);
CREATE TABLE Notifications(
    NotificationID INT AUTO_INCREMENT PRIMARY KEY,
    RequestID INT,
    Message VARCHAR(300),
    SentTime DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY(RequestID)
    REFERENCES EmergencyRequests(RequestID)
);
CREATE TABLE Payments(
    PaymentID INT AUTO_INCREMENT PRIMARY KEY,
    RequestID INT,
    Amount DECIMAL(10,2),
    PaymentDate DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(RequestID)
    REFERENCES EmergencyRequests(RequestID)
);
CREATE TABLE EmergencyHistory(
    HistoryID INT AUTO_INCREMENT PRIMARY KEY,
    RequestID INT,
    CompletionDate DATETIME,
    Remarks VARCHAR(300),
    FOREIGN KEY(RequestID)
    REFERENCES EmergencyRequests(RequestID)
);
-- Users

INSERT INTO Users(FullName,Email,Password,Role)
VALUES
('Ali Khan','ali@gmail.com','123','Patient'),
('Sara Ahmed','sara@gmail.com','123','Admin');

-- Patients

INSERT INTO Patients(UserID,Age,Gender,ContactNo)
VALUES
(1,22,'Male','03001234567');

-- Hospitals

INSERT INTO Hospitals(HospitalName,Address,ContactNo)
VALUES
('City Hospital','Lahore','042123456');

-- Drivers

INSERT INTO Drivers(DriverName,LicenseNumber,ContactNo)
VALUES
('Ahmed Raza','LIC001','03112223333');

-- Ambulances

INSERT INTO Ambulances(VehicleNumber,Status,DriverID)
VALUES
('AMB001','Available',1);

-- Drones

INSERT INTO Drones(DroneModel,BatteryLevel,Status)
VALUES
('DJI Rescue X1',90,'Available');

-- First Aid Kits

INSERT INTO FirstAidKits(KitName,Quantity)
VALUES
('Basic Medical Kit',20);

-- Rescue Teams

INSERT INTO RescueTeams(TeamName,MembersCount)
VALUES
('Alpha Team',5);

-- Locations

INSERT INTO Locations(Latitude,Longitude,AreaName)
VALUES
(31.5204,74.3587,'Lahore');

-- Emergency Requests

INSERT INTO EmergencyRequests
(PatientID,LocationID,EmergencyType,SeverityLevel,Status)
VALUES
(1,1,'Heart Attack','Critical','Pending');

-- Ambulance Assignments

INSERT INTO AmbulanceAssignments(RequestID,AmbulanceID)
VALUES
(1,1);
-- Drone Assignments
INSERT INTO DroneAssignments(DroneID,KitID)
VALUES
(1,1);
-- Notifications
INSERT INTO Notifications(RequestID,Message)
VALUES
(1,'Emergency Request Received');
-- Payments
INSERT INTO Payments(RequestID,Amount)
VALUES
(1,5000);
-- Emergency History
INSERT INTO EmergencyHistory(RequestID,CompletionDate,Remarks)
VALUES
(1,NOW(),'Patient Shifted Successfully');

CREATE VIEW ActiveEmergencies AS
SELECT *
FROM EmergencyRequests
WHERE Status = 'Pending';

CREATE VIEW AvailableAmbulances AS
SELECT *
FROM Ambulances
WHERE Status = 'Available';

CREATE VIEW AvailableDrones AS
SELECT *
FROM Drones
WHERE Status = 'Available';

CREATE VIEW HospitalDirectory AS
SELECT
    HospitalID,
    HospitalName,
    Address,
    ContactNo
FROM Hospitals;

CREATE VIEW PaymentSummary AS
SELECT
    RequestID,
    SUM(Amount) AS TotalAmount
FROM Payments
GROUP BY RequestID;

DELIMITER 

-- Procedure 1: Add Emergency Request

CREATE PROCEDURE AddEmergencyRequest(
    IN pPatientID INT,
    IN pLocationID INT,
    IN pEmergencyType VARCHAR(100),
    IN pSeverity VARCHAR(20)
)
BEGIN

    INSERT INTO EmergencyRequests
    (
        PatientID,
        LocationID,
        EmergencyType,
        SeverityLevel,
        Status
    )
    VALUES
    (
        pPatientID,
        pLocationID,
        pEmergencyType,
        pSeverity,
        'Pending'
    );
END 


-- Procedure 2: Assign Ambulance

CREATE PROCEDURE AssignAmbulance(
    IN pRequestID INT,
    IN pAmbulanceID INT
)
BEGIN
    INSERT INTO AmbulanceAssignments
    (
        RequestID,
        AmbulanceID
    )
    VALUES
    (
        pRequestID,
        pAmbulanceID
    );
UPDATE Ambulances 
SET 
    Status = 'Busy'
WHERE
    AmbulanceID = pAmbulanceID;

END 

-- Procedure 3: Assign Drone
CREATE PROCEDURE AssignDrone(
    IN pDroneID INT,
    IN pKitID INT
)
BEGIN
    INSERT INTO DroneAssignments
    (
        DroneID,
        KitID
    )
    VALUES
    (
        pDroneID,
        pKitID
    );
    UPDATE Drones
    SET Status = 'Busy'
    WHERE DroneID = pDroneID;
END 
DELIMITER ;

DELIMITER 

-- Trigger 1

CREATE TRIGGER trg_AfterEmergencyInsert
AFTER INSERT
ON EmergencyRequests
FOR EACH ROW
BEGIN

    INSERT INTO Notifications
    (
        RequestID,
        Message
    )
    VALUES
    (
        NEW.RequestID,
        'New Emergency Request Received'
    );

END 

-- Trigger 2

CREATE TRIGGER trg_AfterPaymentInsert
AFTER INSERT
ON Payments
FOR EACH ROW
BEGIN

    UPDATE EmergencyRequests
    SET Status = 'Completed'
    WHERE RequestID = NEW.RequestID;
END 
DELIMITER ;

START TRANSACTION;

INSERT INTO EmergencyRequests
(
    PatientID,
    LocationID,
    EmergencyType,
    SeverityLevel,
    Status
)
VALUES
(
    1,
    1,
    'Heart Attack',
    'Critical',
    'Pending'
);

INSERT INTO Notifications
(
    RequestID,
    Message
)
VALUES
(
    LAST_INSERT_ID(),
    'Emergency Request Created'
);
COMMIT;


START TRANSACTION;

INSERT INTO AmbulanceAssignments
(
    RequestID,
    AmbulanceID
)
VALUES
(
    1,
    1
);
UPDATE Ambulances
SET Status = 'Busy'
WHERE AmbulanceID = 1;
COMMIT;

START TRANSACTION;

INSERT INTO DroneAssignments
(
    DroneID,
    KitID
)
VALUES
(
    1,
    1
);
UPDATE Drones
SET Status = 'Busy'
WHERE DroneID = 1;
UPDATE FirstAidKits
SET Quantity = Quantity - 1
WHERE KitID = 1;
COMMIT;