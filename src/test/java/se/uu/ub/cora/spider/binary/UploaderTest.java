/*
 * Copyright 2015, 2016, 2019, 2023, 2025, 2026 Uppsala University Library
 *
 * This file is part of Cora.
 *
 *     Cora is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Cora is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Cora.  If not, see <http://www.gnu.org/licenses/>.
 */
package se.uu.ub.cora.spider.binary;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

import java.text.MessageFormat;
import java.util.Optional;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import se.uu.ub.cora.binary.BinaryException;
import se.uu.ub.cora.binary.BinaryProvider;
import se.uu.ub.cora.data.DataAtomic;
import se.uu.ub.cora.data.DataChild;
import se.uu.ub.cora.data.DataGroup;
import se.uu.ub.cora.data.DataProvider;
import se.uu.ub.cora.data.DataRecord;
import se.uu.ub.cora.data.DataRecordGroup;
import se.uu.ub.cora.data.collected.CollectTerms;
import se.uu.ub.cora.data.spies.DataAtomicSpy;
import se.uu.ub.cora.data.spies.DataFactorySpy;
import se.uu.ub.cora.data.spies.DataGroupSpy;
import se.uu.ub.cora.data.spies.DataRecordGroupSpy;
import se.uu.ub.cora.data.spies.DataResourceLinkSpy;
import se.uu.ub.cora.logger.LoggerProvider;
import se.uu.ub.cora.logger.spies.LoggerFactorySpy;
import se.uu.ub.cora.logger.spies.LoggerSpy;
import se.uu.ub.cora.spider.authentication.AuthenticationException;
import se.uu.ub.cora.spider.authorization.AuthorizationException;
import se.uu.ub.cora.spider.binary.internal.UploaderImp;
import se.uu.ub.cora.spider.data.DataMissingException;
import se.uu.ub.cora.spider.dependency.SpiderInstanceProvider;
import se.uu.ub.cora.spider.dependency.spy.RecordTypeHandlerOldSpy;
import se.uu.ub.cora.spider.record.ConflictException;
import se.uu.ub.cora.spider.record.MisuseException;
import se.uu.ub.cora.spider.record.internal.AuthenticatorSpy;
import se.uu.ub.cora.spider.record.internal.SpiderAuthorizatorSpy;
import se.uu.ub.cora.spider.resourceconvert.spy.ResourceConvertSpy;
import se.uu.ub.cora.spider.spy.ContentAnalyzerInstanceProviderSpy;
import se.uu.ub.cora.spider.spy.ContentAnalyzerSpy;
import se.uu.ub.cora.spider.spy.DataGroupTermCollectorSpy;
import se.uu.ub.cora.spider.spy.MimeTypeToBinaryTypeSpy;
import se.uu.ub.cora.spider.spy.SpiderDependencyProviderSpy;
import se.uu.ub.cora.spider.testspies.RecordReaderSpy;
import se.uu.ub.cora.spider.testspies.RecordUpdaterSpy;
import se.uu.ub.cora.spider.testspies.SpiderInstanceFactorySpy;
import se.uu.ub.cora.storage.ResourceConflictException;
import se.uu.ub.cora.storage.archive.record.ResourceMetadataToUpdate;
import se.uu.ub.cora.storage.spies.RecordStorageSpy;
import se.uu.ub.cora.storage.spies.archive.InputStreamSpy;
import se.uu.ub.cora.storage.spies.archive.ResourceArchiveSpy;

public class UploaderTest {
	private static final String DONE = "done";
	private static final String UPLOADED = "uploaded";
	private static final String SHA512 = "SHA-512";
	private static final String EXPECTED_ORIGINAL_FILE_NAME = "expectedOriginalFileName";
	private static final String EXPECTED_FILE_SIZE = "expectedFileSize";
	private static final String EXPECTED_CHECKSUM = "expectedChecksum";
	private static final String ACTION_UPLOAD = "upload";
	private static final String ERR_MSG_AUTHENTICATION = "Uploading error: Not possible to upload "
			+ "resource due the user could not be authenticated, for type {0} and id {1}.";
	private static final String ERR_MSG_AUTHORIZATION = "Uploading error: Not possible to upload "
			+ "resource due the user could not be authorizated, for type {0} and id {1}.";
	private static final String MIME_TYPE_GENERIC = "application/octet-stream";
	private static final String SOME_RECORD_ID = "someRecordId";
	private static final String SOME_AUTH_TOKEN = "someAuthToken";
	private static final String OTHER_THAN_BINARY_TYPE = "someRecordType";
	private static final String BINARY_RECORD_TYPE = "binary";
	private static final String SOME_RESOURCE_TYPE = "someResourceType";
	private static final String SOME_EXCEPTION_MESSAGE = "someExceptionMessage";
	private static final String ERR_MESSAGE_MISUSE = "Uploading error: Invalid record type, "
			+ "for type {0} and {1}, must be (binary).";
	private static final String RESOURCE_TYPE_MASTER = "master";
	private static final String ERR_MESAGE_MISSING_RESOURCE_STREAM = "Uploading error: Nothing to "
			+ "upload, resource stream is missing for type {0} and id {1}.";
	private static final Object SOME_PERMISSION_UNIT = "somePermissionUnit";
	private InputStreamSpy someStream;
	private RecordUpdaterSpy recordUpdater;
	private AuthenticatorSpy authenticator;
	private SpiderAuthorizatorSpy authorizator;
	private ResourceArchiveSpy resourceArchive;
	private RecordStorageSpy recordStorage;
	private UploaderImp uploader;
	private DataGroupTermCollectorSpy termCollector;
	private SpiderDependencyProviderSpy dependencyProvider;
	private SpiderInstanceFactorySpy spiderInstanceFactory;
	private DataFactorySpy dataFactorySpy;
	private RecordTypeHandlerOldSpy recordTypeHandler;
	private LoggerFactorySpy loggerFactory;
	private ContentAnalyzerInstanceProviderSpy contentAnalyzeInstanceProviderSpy;
	private ResourceConvertSpy resourceConvert;
	private DataRecordGroupSpy dataRecordGroupSpy;
	private DataGroupSpy recordInfo = new DataGroupSpy();
	private MimeTypeToBinaryTypeSpy mimeTypeToBinaryType;
	private ContentAnalyzerSpy contentAnalyzer;
	private LoggerSpy logger;
	private DataRecord returnedRecord;
	private DataRecordGroup returnedRecordGroup;

	@BeforeMethod
	public void beforeMethod() {
		mimeTypeToBinaryType = new MimeTypeToBinaryTypeSpy();

		dependencyProvider = new SpiderDependencyProviderSpy();
		dataFactorySpy = new DataFactorySpy();

		DataProvider.onlyForTestSetDataFactory(dataFactorySpy);
		setUpSpiderInstanceProvider();
		setUpDependencyProvider();
		setLogger();
		setContentAnalyzer();

		someStream = new InputStreamSpy();
		resourceConvert = new ResourceConvertSpy();

		uploader = UploaderImp.usingDependencyProviderAndResourceConvertAndMimeTypeToBinaryType(
				dependencyProvider, resourceConvert, mimeTypeToBinaryType);
	}

	private void setUpSpiderInstanceProvider() {
		recordUpdater = new RecordUpdaterSpy();
		spiderInstanceFactory = new SpiderInstanceFactorySpy();
		spiderInstanceFactory.MRV.setDefaultReturnValuesSupplier("factorRecordUpdater",
				() -> recordUpdater);

		SpiderInstanceProvider.setSpiderInstanceFactory(spiderInstanceFactory);
	}

	private void setUpDependencyProvider() {
		authenticator = new AuthenticatorSpy();
		dependencyProvider.MRV.setDefaultReturnValuesSupplier("getAuthenticator",
				() -> authenticator);

		authorizator = new SpiderAuthorizatorSpy();
		dependencyProvider.MRV.setDefaultReturnValuesSupplier("getSpiderAuthorizator",
				() -> authorizator);

		recordStorage = new RecordStorageSpy();
		dataRecordGroupSpy = createDataRecordGroupSpy();
		recordStorage.MRV.setDefaultReturnValuesSupplier("read", () -> dataRecordGroupSpy);
		dependencyProvider.MRV.setDefaultReturnValuesSupplier("getRecordStorage",
				() -> recordStorage);

		resourceArchive = new ResourceArchiveSpy();
		dependencyProvider.MRV.setDefaultReturnValuesSupplier("getResourceArchive",
				() -> resourceArchive);

		recordTypeHandler = new RecordTypeHandlerOldSpy();
		recordTypeHandler.MRV.setDefaultReturnValuesSupplier("getDefinitionId",
				() -> "someDefintion");
		dependencyProvider.MRV.setDefaultReturnValuesSupplier(
				"getRecordTypeHandlerUsingDataRecordGroup", () -> recordTypeHandler);

		termCollector = new DataGroupTermCollectorSpy();
		dependencyProvider.MRV.setDefaultReturnValuesSupplier("getDataGroupTermCollector",
				() -> termCollector);
	}

	private DataRecordGroupSpy createDataRecordGroupSpy() {
		DataRecordGroupSpy localDataRecordGroupSpy = new DataRecordGroupSpy();
		localDataRecordGroupSpy.MRV.setDefaultReturnValuesSupplier("getDataDivider",
				() -> "someDataDivider");
		localDataRecordGroupSpy.MRV.setSpecificReturnValuesSupplier("getFirstChildOfTypeAndName",
				() -> recordInfo, DataGroup.class, "recordInfo");
		return localDataRecordGroupSpy;
	}

	private void setLogger() {
		loggerFactory = new LoggerFactorySpy();
		LoggerProvider.setLoggerFactory(loggerFactory);
		loggerFactory.MRV.setDefaultReturnValuesSupplier("factorForClass", () -> logger);
		logger = new LoggerSpy();
	}

	private void setContentAnalyzer() {
		contentAnalyzeInstanceProviderSpy = new ContentAnalyzerInstanceProviderSpy();
		BinaryProvider
				.onlyForTestSetContentAnalyzerInstanceProvider(contentAnalyzeInstanceProviderSpy);
		contentAnalyzer = new ContentAnalyzerSpy();
		contentAnalyzeInstanceProviderSpy.MRV.setDefaultReturnValuesSupplier("getContentAnalyzer",
				() -> contentAnalyzer);
	}

	@Test
	public void testLoggerStarted() {
		loggerFactory.MCR.assertParameters("factorForClass", 0, UploaderImp.class);
	}

	@Test
	public void testUploadStoreResourceIntoArchive() {
		DataRecord binaryRecord = uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);

		DataRecordGroupSpy readDataRecordGroup = testReadRecord();
		var dataDivider = testGetDataDivider(readDataRecordGroup);
		testCreateInArchive(dataDivider);
		assertTrue(binaryRecord instanceof DataRecord);
	}

	private Object testGetDataDivider(DataRecordGroupSpy readDataRecordGroup) {
		return readDataRecordGroup.MCR.assertCalledParametersReturn("getDataDivider");
	}

	private DataRecordGroupSpy testReadRecord() {
		dependencyProvider.MCR.assertParameters("getRecordStorage", 0);
		dependencyProvider.MCR.assertReturn("getRecordStorage", 0, recordStorage);
		recordStorage.MCR.assertParameters("read", 0, BINARY_RECORD_TYPE, SOME_RECORD_ID);
		return (DataRecordGroupSpy) recordStorage.MCR.getReturnValue("read", 0);
	}

	private void testCreateInArchive(Object dataDivider) {
		dependencyProvider.MCR.assertParameters("getResourceArchive", 0);
		dependencyProvider.MCR.assertReturn("getResourceArchive", 0, resourceArchive);
		resourceArchive.MCR.assertParameters("createMasterResource", 0, dataDivider,
				BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream, MIME_TYPE_GENERIC);
	}

	@Test
	public void testUploadUserAuthenticated() {
		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);

		dependencyProvider.MCR.assertParameters("getAuthenticator", 0);
		authenticator.MCR.assertParameters("getUserForToken", 0, SOME_AUTH_TOKEN);
	}

	@Test
	public void testUploadUserNotAuthenticated() {
		authenticator.MRV.setAlwaysThrowException("getUserForToken",
				new AuthenticationException(SOME_EXCEPTION_MESSAGE));
		try {
			uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
					RESOURCE_TYPE_MASTER);
			fail("It should throw Exception");
		} catch (Exception e) {
			assertTrue(e instanceof AuthenticationException,
					"AuthenticationException should be thrown");
			assertEquals(e.getMessage(), MessageFormat.format(ERR_MSG_AUTHENTICATION,
					BINARY_RECORD_TYPE, SOME_RECORD_ID));
			assertEquals(e.getCause().getMessage(), SOME_EXCEPTION_MESSAGE);
		}
	}

	@Test
	public void testUploadUserAuthorized() {
		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);

		dependencyProvider.MCR.assertParameters("getDataGroupTermCollector", 0);
		recordTypeHandler.MCR.assertParameters("getDefinitionId", 0);
		var definitionId = recordTypeHandler.MCR.getReturnValue("getDefinitionId", 0);
		var binaryRecord = (DataRecordGroupSpy) recordStorage.MCR.getReturnValue("read", 0);

		termCollector.MCR.assertParameters("collectTerms", 0, definitionId, binaryRecord);

		var user = authenticator.MCR.getReturnValue("getUserForToken", 0);
		CollectTerms collectedTerms = (CollectTerms) termCollector.MCR
				.getReturnValue("collectTerms", 0);
		dependencyProvider.MCR.assertParameters("getSpiderAuthorizator", 0);
		authorizator.MCR.assertParameters(
				"checkUserIsAuthorizedForActionOnRecordTypeAndCollectedData", 0, user,
				ACTION_UPLOAD, BINARY_RECORD_TYPE, collectedTerms.permissionTerms);
	}

	@Test
	public void testUploadUserNotAuthorizated() {
		authorizator.MRV.setAlwaysThrowException(
				"checkUserIsAuthorizedForActionOnRecordTypeAndCollectedData",
				new AuthorizationException(SOME_EXCEPTION_MESSAGE));
		try {
			uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
					RESOURCE_TYPE_MASTER);
			fail("It should throw Exception");
		} catch (Exception e) {
			assertTrue(e instanceof AuthorizationException,
					"AuthorizationException should be thrown");
			assertEquals(e.getMessage(), MessageFormat.format(ERR_MSG_AUTHORIZATION,
					BINARY_RECORD_TYPE, SOME_RECORD_ID));
			assertEquals(e.getCause().getMessage(), SOME_EXCEPTION_MESSAGE);
		}
	}

	@Test
	public void testUploadUserAuthorized_recordDoesNotUsePermissionUnit() {
		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);

		assertUserCheckGotPassedPermissionUnits();
	}

	private void assertUserCheckGotPassedPermissionUnits() {
		var user = authenticator.MCR.getReturnValue("getUserForToken", 0);
		CollectTerms collectedTerms = (CollectTerms) termCollector.MCR
				.getReturnValue("collectTerms", 0);
		authorizator.MCR.assertParameters(
				"checkUserIsAuthorizedForActionOnRecordTypeAndCollectedData", 0, user,
				ACTION_UPLOAD, BINARY_RECORD_TYPE, collectedTerms.permissionTerms);
	}

	@Test
	public void testUploadUserAuthorized_recordUsesUsePermissionUnit_userHasPermissionUnit() {
		setupRecordTypeToUsePermissionUnit();
		setupDataRecordGroupToHaveSomePermissionUnit();

		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);

		assertUserCheckGotPassedPermissionUnits();
	}

	@Test(expectedExceptions = AuthorizationException.class, expectedExceptionsMessageRegExp = ""
			+ "Uploading error: Not possible to upload "
			+ "resource due the binary not having any permission unit, for type binary and"
			+ " id someRecordId.")
	public void testUploadUserAuthorized_recordUsesUsePermissionUnit_recordDoesNotHavePermissionUnit() {
		setupRecordTypeToUsePermissionUnit();
		setupDataRecordGroupToNotHaveAnyPermissionUnit();

		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);
	}

	@Test(expectedExceptions = AuthorizationException.class, expectedExceptionsMessageRegExp = ""
			+ "Uploading error: Not possible to upload "
			+ "resource due the user not having required permission unit, for type binary and"
			+ " id someRecordId.")
	public void testUploadUserAuthorized_recordUsesUsePermissionUnit_userDoesNotHavePermissionUnit() {
		setupRecordTypeToUsePermissionUnit();
		setupDataRecordGroupToHaveSomePermissionUnit();
		setupAuthorizatorToThrowUnauthorizedExcpetionForCheckUserIsAuthorizedForPemissionUnit();

		uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
				RESOURCE_TYPE_MASTER);
	}

	private void setupDataRecordGroupToNotHaveAnyPermissionUnit() {
		dataRecordGroupSpy.MRV.setDefaultReturnValuesSupplier("getPermissionUnit", Optional::empty);
	}

	private void setupRecordTypeToUsePermissionUnit() {
		recordTypeHandler.MRV.setDefaultReturnValuesSupplier("usePermissionUnit", () -> true);
	}

	private void setupDataRecordGroupToHaveSomePermissionUnit() {
		dataRecordGroupSpy.MRV.setDefaultReturnValuesSupplier("getPermissionUnit",
				() -> Optional.of(SOME_PERMISSION_UNIT));
	}

	private void setupAuthorizatorToThrowUnauthorizedExcpetionForCheckUserIsAuthorizedForPemissionUnit() {
		authorizator.MRV.setAlwaysThrowException("checkUserIsAuthorizedForPemissionUnit",
				new AuthorizationException("error for test"));
	}

	private void ensureNoUploadLogicStarts() {
		authenticator.MCR.assertMethodWasCalled("getUserForToken");
		authorizator.MCR.assertMethodNotCalled(
				"checkUserIsAuthorizedForActionOnRecordTypeAndCollectedData");
		ensureInternalNoUploadLogicStarts();
	}

	private void ensureInternalNoUploadLogicStarts() {
		recordStorage.MCR.assertMethodNotCalled("read");
		resourceArchive.MCR.assertMethodNotCalled("create");
		recordUpdater.MCR.assertMethodNotCalled("updateRecord");
	}

	@org.testng.annotations.DataProvider(name = "upploadAndInternalUpload_otherBinaryType")
	public Object[][] upploadAndInternalUploadOtherBinaryType() {
		Runnable externalUpload = () -> uploader.upload(SOME_AUTH_TOKEN, OTHER_THAN_BINARY_TYPE,
				SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);
		Runnable internalUpload = () -> uploader.internalUpload(SOME_AUTH_TOKEN,
				OTHER_THAN_BINARY_TYPE, SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);

		return new Object[][] { { externalUpload, (Runnable) this::ensureNoUploadLogicStarts },
				{ internalUpload, (Runnable) this::ensureInternalNoUploadLogicStarts } };
	}

	@Test(dataProvider = "upploadAndInternalUpload_otherBinaryType")
	public void testUploadExceptionTypeDifferentThanBinary(Runnable uploader, Runnable check) {
		try {
			uploader.run();
			fail("It should throw exception");
		} catch (Exception e) {
			assertTrue(e instanceof MisuseException);
			assertEquals(e.getMessage(), MessageFormat.format(ERR_MESSAGE_MISUSE,
					OTHER_THAN_BINARY_TYPE, SOME_RECORD_ID));
			check.run();
		}
	}

	@org.testng.annotations.DataProvider(name = "upploadAndInternalUpload_otherResourceType")
	public Object[][] upploadAndInternalUploadOtherResourceType() {
		Runnable externalUpload = () -> uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, someStream, SOME_RESOURCE_TYPE);
		Runnable internalUpload = () -> uploader.internalUpload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, someStream, SOME_RESOURCE_TYPE);

		return new Object[][] { { externalUpload, (Runnable) this::ensureNoUploadLogicStarts },
				{ internalUpload, (Runnable) this::ensureInternalNoUploadLogicStarts } };
	}

	@Test(dataProvider = "upploadAndInternalUpload_otherResourceType")
	public void testUploadExceptionResourceTypeDifferentThanMasterGeneric(Runnable uploader,
			Runnable check) {
		try {
			uploader.run();
			fail("It should throw exception");
		} catch (Exception e) {
			assertTrue(e instanceof MisuseException);
			assertEquals(e.getMessage(), "Only master can be uploaded.");
			check.run();
		}
	}

	@org.testng.annotations.DataProvider(name = "upploadAndInternalUpload_missingResourceStream")
	public Object[][] upploadAndInternalUploadMissingResourceStream() {
		Runnable externalUpload = () -> uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, null, RESOURCE_TYPE_MASTER);
		Runnable internalUpload = () -> uploader.internalUpload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, null, RESOURCE_TYPE_MASTER);

		return new Object[][] { { externalUpload, (Runnable) this::ensureNoUploadLogicStarts },
				{ internalUpload, (Runnable) this::ensureInternalNoUploadLogicStarts } };
	}

	@Test(dataProvider = "upploadAndInternalUpload_missingResourceStream")
	public void testUploadExceptionWhenResourceStreamIsMissing(Runnable uploader, Runnable check) {
		try {
			uploader.run();
			fail("It should throw exception");
		} catch (Exception e) {
			assertTrue(e instanceof DataMissingException);
			assertEquals(e.getMessage(), MessageFormat.format(ERR_MESAGE_MISSING_RESOURCE_STREAM,
					BINARY_RECORD_TYPE, SOME_RECORD_ID));
			check.run();
		}
	}

	@org.testng.annotations.DataProvider(name = "upploadAndInternalUpload")
	public Object[][] upploadAndInternalUpload() {
		Runnable externalUpload = () -> {
			returnedRecord = uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID,
					someStream, RESOURCE_TYPE_MASTER);
		};
		Runnable internalUpload = () -> {
			returnedRecordGroup = uploader.internalUpload("userSpy", BINARY_RECORD_TYPE,
					SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);
		};

		return new Object[][] { { externalUpload }, { internalUpload } };
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadStoreResourceDataintoStorageWithoutChecksum(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = new DataRecordGroupSpy();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstChildOfTypeAndName",
				() -> recordInfo, DataGroup.class, "recordInfo");

		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_ORIGINAL_FILE_NAME, "originalFileName");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_FILE_SIZE, "expectedFileSize");
		recordStorage.MRV.setDefaultReturnValuesSupplier("read", () -> readBinarySpy);

		uploader.run();

		recordUpdater.MCR.assertParameter("internalUpdateRecord", 0, "recordGroup", readBinarySpy);

		assertMasterIsCorrect(readBinarySpy, RESOURCE_TYPE_MASTER);
		assertRemoveExpectedFieldsFromBinaryRecord(readBinarySpy);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadStatusUploadedForPdf(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("application/pdf");

		uploader.run();

		assertSetStatus(UPLOADED);
	}

	private void assertSetStatus(String status) {
		recordInfo.MCR.assertCalledParameters("removeFirstChildWithTypeAndName", DataAtomic.class,
				"status");
		DataAtomicSpy statusAtomic = (DataAtomicSpy) dataFactorySpy.MCR
				.assertCalledParametersReturn("factorAtomicUsingNameInDataAndValue", "status",
						status);
		recordInfo.MCR.assertCalledParameters("addChild", statusAtomic);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadStatusUploadedForImage(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("image/whatever");

		uploader.run();

		assertSetStatus(UPLOADED);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadStatusDoneForOtherMimeTypes(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("other/whatever");

		// uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
		// RESOURCE_TYPE_MASTER);
		uploader.run();

		assertSetStatus(DONE);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadStoreResourceDataIntoStorage(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = new DataRecordGroupSpy();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstChildOfTypeAndName",
				() -> recordInfo, DataGroup.class, "recordInfo");

		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_ORIGINAL_FILE_NAME, "originalFileName");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_FILE_SIZE, "expectedFileSize");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("containsChildWithNameInData",
				() -> false, "expectedChecksum");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_CHECKSUM, "expectedChecksum");
		recordStorage.MRV.setDefaultReturnValuesSupplier("read", () -> readBinarySpy);

		uploader.run();

		assertMasterIsCorrect(readBinarySpy, RESOURCE_TYPE_MASTER);
		assertRemoveExpectedFieldsFromBinaryRecord(readBinarySpy);

		assertStoreToStorageUsingInternalMethod(readBinarySpy, 0);
	}

	private void assertStoreToStorageUsingInternalMethod(DataRecordGroupSpy readBinarySpy,
			int callNumber) {
		recordUpdater.MCR.assertParameters("internalUpdateRecord", callNumber, "userSpy",
				readBinarySpy);
	}

	@Test
	public void testUploadReturnsReadRecordFromStorage() {
		DataRecord returnedRecord2 = uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);

		assertUploadReturnsReadRecordFromStorage(returnedRecord2);
	}

	private void assertUploadReturnsReadRecordFromStorage(DataRecord returnedRecord) {
		RecordReaderSpy recordReader = (RecordReaderSpy) spiderInstanceFactory.MCR
				.getReturnValue("factorRecordReader", 0);
		recordReader.MCR.assertParameters("readRecord", 0, SOME_AUTH_TOKEN, BINARY_RECORD_TYPE,
				SOME_RECORD_ID);
		recordReader.MCR.assertReturn("readRecord", 0, returnedRecord);
	}

	@Test
	public void testInternalUploadReturnsReadRecordFromStorage() {
		DataRecordGroup returnedRecord2 = uploader.internalUpload("userSpy", BINARY_RECORD_TYPE,
				SOME_RECORD_ID, someStream, RESOURCE_TYPE_MASTER);

		assertInternalUploadReturnsReadRecordFromStorage(returnedRecord2);
	}

	private void assertInternalUploadReturnsReadRecordFromStorage(DataRecordGroup returnedRecord) {
		var readGroup = recordStorage.MCR.assertCalledParametersReturn("read", BINARY_RECORD_TYPE,
				SOME_RECORD_ID);
		assertSame(readGroup, returnedRecord);
	}

	private void assertAddProccessingMessage(String message) {
		String repeatId = (String) dataFactorySpy.MCR
				.getParameterForMethodAndCallNumberAndParameter(
						"factorAtomicUsingNameInDataAndValueAndRepeatId", 0, "repeatId");
		assertEquals(repeatId.length(), 13);

		DataAtomicSpy messageAtomic = (DataAtomicSpy) dataFactorySpy.MCR
				.assertCalledParametersReturn("factorAtomicUsingNameInDataAndValueAndRepeatId",
						"processingMessage", message);
		recordInfo.MCR.assertCalledParameters("addChild", messageAtomic);
	}

	private void assertMasterIsCorrect(DataRecordGroupSpy readBinarySpy,
			String resourceTypeMaster) {
		DataGroupSpy master = (DataGroupSpy) dataFactorySpy.MCR
				.assertCalledParametersReturn("factorGroupUsingNameInData", resourceTypeMaster);

		DataAtomicSpy resourceId = (DataAtomicSpy) dataFactorySpy.MCR.assertCalledParametersReturn(
				"factorAtomicUsingNameInDataAndValue", "resourceId", SOME_RECORD_ID + "-master");

		var detectedMimeType = contentAnalyzer.MCR.getReturnValue("getMimeType", 0);

		DataResourceLinkSpy resourceLink = (DataResourceLinkSpy) dataFactorySpy.MCR
				.assertCalledParametersReturn(
						"factorResourceLinkUsingNameInDataAndTypeAndIdAndMimeType", "master",
						"binary", "someRecordId", detectedMimeType);

		DataAtomicSpy fileSize = (DataAtomicSpy) dataFactorySpy.MCR.assertCalledParametersReturn(
				"factorAtomicUsingNameInDataAndValue", "fileSize", "someFileSize");
		DataAtomicSpy mimeType = (DataAtomicSpy) dataFactorySpy.MCR.assertCalledParametersReturn(
				"factorAtomicUsingNameInDataAndValue", "mimeType", "someMimeType");
		DataAtomicSpy checksum = (DataAtomicSpy) dataFactorySpy.MCR.assertCalledParametersReturn(
				"factorAtomicUsingNameInDataAndValue", "checksum", "someChecksumSHA512");
		DataAtomicSpy checksumType = (DataAtomicSpy) dataFactorySpy.MCR
				.assertCalledParametersReturn("factorAtomicUsingNameInDataAndValue", "checksumType",
						SHA512);

		DataChild originalFileName = (DataChild) readBinarySpy.MCR
				.assertCalledParametersReturn("getFirstChildWithNameInData", "originalFileName");

		readBinarySpy.MCR.assertParameters("addChild", 0, master);
		master.MCR.assertParameters("addChild", 0, resourceId);
		master.MCR.assertParameters("addChild", 1, resourceLink);
		master.MCR.assertParameters("addChild", 2, fileSize);
		master.MCR.assertParameters("addChild", 3, mimeType);
		master.MCR.assertParameters("addChild", 4, checksum);
		master.MCR.assertParameters("addChild", 5, checksumType);
		master.MCR.assertParameters("addChild", 6, originalFileName);
	}

	private void assertRemoveExpectedFieldsFromBinaryRecord(DataRecordGroupSpy readBinarySpy) {
		readBinarySpy.MCR.assertCalledParameters("removeFirstChildWithNameInData",
				"originalFileName");
		readBinarySpy.MCR.assertCalledParameters("removeFirstChildWithNameInData",
				"expectedFileSize");
		readBinarySpy.MCR.assertCalledParameters("removeFirstChildWithNameInData",
				"expectedChecksum");
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testResourceReadFromArchive(Runnable uploader) {
		// uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
		// RESOURCE_TYPE_MASTER);
		uploader.run();

		DataRecordGroupSpy readDataRecordGroup = (DataRecordGroupSpy) recordStorage.MCR
				.getReturnValue("read", 0);
		var dataDivider = testGetDataDivider(readDataRecordGroup);

		resourceArchive.MCR.assertParameters("readMasterResourceMetadata", 0, dataDivider,
				BINARY_RECORD_TYPE, SOME_RECORD_ID);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testResourceReadFromArchiveSentToContentAnalyzer(Runnable uploader) {
		// uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
		// RESOURCE_TYPE_MASTER);
		uploader.run();

		var resourceFromArchive = resourceArchive.MCR.getReturnValue("readMasterResource", 0);

		contentAnalyzeInstanceProviderSpy.MCR.assertParameters("getContentAnalyzer", 0);
		contentAnalyzer.MCR.assertParameters("getMimeType", 0, resourceFromArchive);
	}

	// Duplicerar testResourceReadFromArchive
	// @Test
	// public void testReadResourceMetadataCalled() {
	// uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
	// RESOURCE_TYPE_MASTER);
	//
	// DataRecordGroupSpy readDataRecordGroup = (DataRecordGroupSpy) recordStorage.MCR
	// .getReturnValue("read", 0);
	//
	// var dataDivider = testGetDataDivider(readDataRecordGroup);
	//
	// resourceArchive.MCR.assertParameters("readMasterResourceMetadata", 0, dataDivider,
	// BINARY_RECORD_TYPE, SOME_RECORD_ID);
	// }

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testCallUpdateResourceArchiveMetadata(Runnable uploader) {
		// uploader.upload(SOME_AUTH_TOKEN, BINARY_RECORD_TYPE, SOME_RECORD_ID, someStream,
		// RESOURCE_TYPE_MASTER);
		uploader.run();

		DataRecordGroupSpy readDataRecordGroup = (DataRecordGroupSpy) recordStorage.MCR
				.getReturnValue("read", 0);
		var dataDivider = testGetDataDivider(readDataRecordGroup);
		resourceArchive.MCR.assertParameters("updateMasterResourceMetadata", 0, dataDivider,
				BINARY_RECORD_TYPE, SOME_RECORD_ID);

		assertResourceMetadata(readDataRecordGroup);
	}

	private void assertResourceMetadata(DataRecordGroupSpy readDataRecordGroup) {
		ResourceMetadataToUpdate resourceMetadata = (ResourceMetadataToUpdate) resourceArchive.MCR
				.getParameterForMethodAndCallNumberAndParameter("updateMasterResourceMetadata", 0,
						"resourceMetadataToUpdate");

		contentAnalyzeInstanceProviderSpy.MCR.assertParameters("getContentAnalyzer", 0);

		contentAnalyzer.MCR.assertReturn("getMimeType", 0, resourceMetadata.mimeType());

		readDataRecordGroup.MCR.assertParameters("getFirstAtomicValueWithNameInData", 0,
				"originalFileName");
		readDataRecordGroup.MCR.assertReturn("getFirstAtomicValueWithNameInData", 0,
				resourceMetadata.originalFileName());
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testCallUpdateSendsMessageForReadMetadataAndConvertSmallFormats(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("image/whatever");

		uploader.run();

		DataRecordGroupSpy readDataRecordGroup = testReadRecord();
		var dataDivider = testGetDataDivider(readDataRecordGroup);

		resourceConvert.MCR.assertParameters("sendMessageForAnalyzingAndConvertingImages", 0,
				dataDivider, BINARY_RECORD_TYPE, SOME_RECORD_ID, "image/whatever");
		resourceConvert.MCR.assertMethodNotCalled("sendMessageToConvertPdfToThumbnails");
	}

	private void setContentAnalyzerUsingMediaTypeToReturn(String mediaType) {
		ContentAnalyzerSpy contentAnalyzerSpy = new ContentAnalyzerSpy();

		contentAnalyzerSpy.MRV.setDefaultReturnValuesSupplier("getMimeType", () -> mediaType);
		contentAnalyzeInstanceProviderSpy.MRV.setDefaultReturnValuesSupplier("getContentAnalyzer",
				() -> contentAnalyzerSpy);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testCallUpdateSendsMessageToConvertPdf(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("application/pdf");

		uploader.run();

		DataRecordGroupSpy readDataRecordGroup = testReadRecord();
		var dataDivider = testGetDataDivider(readDataRecordGroup);

		resourceConvert.MCR.assertParameters("sendMessageToConvertPdfToThumbnails", 0, dataDivider,
				BINARY_RECORD_TYPE, SOME_RECORD_ID);
		resourceConvert.MCR.assertMethodNotCalled("sendMessageForAnalyzingAndConvertingImages");
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testUploadOtherThanImageIsNotSentToAnalyzeAndConvert(Runnable uploader) {
		uploader.run();

		resourceConvert.MCR.assertMethodNotCalled("sendMessageForAnalyzingAndConvertingImages");
		resourceConvert.MCR.assertMethodNotCalled("sendMessageToConvertPdfToThumbnails");
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testSetBinaryTypeToCorrectType(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("image/whatever");

		uploader.run();

		mimeTypeToBinaryType.MCR.assertParameters("toBinaryType", 0, "image/whatever");
		String binaryType = (String) mimeTypeToBinaryType.MCR.getReturnValue("toBinaryType", 0);
		dataRecordGroupSpy.MCR.assertParameters("addAttributeByIdWithValue", 0, "type", binaryType);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testFileSizeMismatch(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = setupReadSpyForIntegrityCheck();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("containsChildWithNameInData", () -> true,
				"expectedFileSize");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_FILE_SIZE, "expectedFileSize");
		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {
			assertTrue(e instanceof ArchiveDataIntergrityException);
			String verificationMessage = "The file size verification of uploaded data failed: the "
					+ "actual value was: someFileSize but the expected value was: expectedFileSize.";
			assertEquals(e.getMessage(), verificationMessage);
			resourceArchive.MCR.assertMethodWasCalled("delete");
			resourceArchive.MCR.assertMethodNotCalled("readMasterResource");

		}
	}

	private DataRecordGroupSpy setupReadSpyForIntegrityCheck() {
		DataRecordGroupSpy readBinarySpy = new DataRecordGroupSpy();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstChildOfTypeAndName",
				() -> recordInfo, DataGroup.class, "recordInfo");

		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_ORIGINAL_FILE_NAME, "originalFileName");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_CHECKSUM, "expectedChecksum");
		readBinarySpy.MRV.setDefaultReturnValuesSupplier("getDataDivider", () -> "someDataDivider");
		recordStorage.MRV.setDefaultReturnValuesSupplier("read", () -> readBinarySpy);
		return readBinarySpy;
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testExpectedFileSizeMatch(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = setupReadSpyForIntegrityCheck();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("containsChildWithNameInData", () -> true,
				"expectedFileSize");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> "someFileSize", "expectedFileSize");
		uploader.run();
		resourceArchive.MCR.assertMethodNotCalled("delete");
		resourceArchive.MCR.assertMethodWasCalled("readMasterResource");
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testChecksumMismatch(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = setupReadSpyForIntegrityCheck();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("containsChildWithNameInData", () -> true,
				"expectedChecksum");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> EXPECTED_FILE_SIZE, "expectedFileSize");

		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {
			assertTrue(e instanceof ArchiveDataIntergrityException);

			String verificationMessage = "The checksum verification of uploaded data failed: the "
					+ "actual value was: someChecksumSHA512 but the expected value was: expectedChecksum.";

			assertEquals(e.getMessage(), verificationMessage);
			resourceArchive.MCR.assertMethodWasCalled("delete");
			resourceArchive.MCR.assertMethodNotCalled("readMasterResource");

		}
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testContentAnalyzerFailsThenRemoveUploadedFile(Runnable uploader) {
		var originialException = BinaryException.withMessage("someError");
		contentAnalyzer.MRV.setAlwaysThrowException("getMimeType", originialException);

		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {

			// TODO: Should throw 415 Unsupported Media Type
			assertTrue(e instanceof ArchiveDataIntergrityException);
			assertEquals(e.getMessage(), "The mimeType of the file could not determined. Make sure "
					+ "the file is readable and has a known mimeType, and try to upload again.");
			assertEquals(e.getCause(), originialException);
			resourceArchive.MCR.assertParameters("delete", 0, "someDataDivider", BINARY_RECORD_TYPE,
					SOME_RECORD_ID);

			logger.MCR.assertParameters("logErrorUsingMessageAndException", 0,
					"Could not determine the mimeType of the file for binary record, with "
							+ "dataDivider: someDataDivider, type: binary and id: someRecordId.",
					originialException);

			resourceArchive.MCR.assertMethodNotCalled("updateMasterResourceMetadata");
		}
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testRecordCouldNotBeUpdatedThenRemoveUploadedFile(Runnable uploader) {
		var originialException = new RuntimeException("someError");
		resourceArchive.MRV.setAlwaysThrowException("updateMasterResourceMetadata",
				originialException);

		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {

			assertTrue(e instanceof ArchiveDataIntergrityException);
			assertEquals(e.getMessage(),
					"The metadata for the updated file could not be stored in the system. "
							+ "Please try again later. If the problem persists, contact support.");

			resourceArchive.MCR.assertParameters("delete", 0, "someDataDivider", BINARY_RECORD_TYPE,
					SOME_RECORD_ID);

			logger.MCR.assertParameters("logErrorUsingMessageAndException", 0,
					"Metadata could not be updated for binary record, with "
							+ "dataDivider: someDataDivider, type: binary and id: someRecordId.",
					originialException);

			resourceConvert.MCR.assertMethodNotCalled("sendMessageForAnalyzingAndConvertingImages");
			resourceConvert.MCR.assertMethodNotCalled("sendMessageToConvertPdfToThumbnails");
		}
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testExpectedChecksumMatch(Runnable uploader) {
		DataRecordGroupSpy readBinarySpy = setupReadSpyForIntegrityCheck();
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("containsChildWithNameInData", () -> true,
				"expectedChecksum");
		readBinarySpy.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> "someChecksumSHA512", "expectedChecksum");

		uploader.run();

		resourceArchive.MCR.assertMethodNotCalled("delete");
		resourceArchive.MCR.assertMethodWasCalled("readMasterResource");
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testFailedToSendToConverters(Runnable uploader) {
		setContentAnalyzerUsingMediaTypeToReturn("image/whatever");
		RuntimeException originException = new RuntimeException();
		resourceConvert.MRV.setAlwaysThrowException("sendMessageForAnalyzingAndConvertingImages",
				originException);

		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {
			assertTrue(e instanceof RuntimeException);

			String message = "Could not send file to converters due to an error. Try to resend it again "
					+ "later. If problem persists contact support.";

			assertEquals(e.getMessage(), message);
			logger.MCR.assertParameters("logErrorUsingMessageAndException", 0, message,
					originException);

			DataRecordGroupSpy readBinarySpy = getReadRecordFromStorage();
			assertSetStatus("failed");
			assertAddProccessingMessage(message);
			assertStoreToStorageUsingInternalMethod(readBinarySpy, 1);
		}
	}

	private DataRecordGroupSpy getReadRecordFromStorage() {
		return (DataRecordGroupSpy) recordStorage.MCR.getReturnValue("read", 0);
	}

	@Test(dataProvider = "upploadAndInternalUpload")
	public void testResourceAlreadyUploaded(Runnable uploader) {
		ResourceConflictException originException = ResourceConflictException
				.withMessage("someError");
		resourceArchive.MRV.setAlwaysThrowException("createMasterResource", originException);

		try {
			uploader.run();
			fail("An exception should have been thrown");
		} catch (Exception e) {
			assertTrue(e instanceof ConflictException);

			String message = "Resource already uploaded for type: binary and id: " + SOME_RECORD_ID;

			assertEquals(e.getMessage(), message);
			assertSame(e.getCause(), originException);
		}
	}

	@Test
	public void testOnlyForTestGetResourceConvert() {
		assertEquals(uploader.onlyForTestGetResourceConvert(), resourceConvert);
	}

	@Test
	public void testOnlyForTestGetDependencyConverter() {
		assertEquals(uploader.onlyForTestGetDependecyProvider(), dependencyProvider);
	}

	@Test
	public void testOnlyForTestGetMimeTypeToBinaryConvert() {
		assertEquals(uploader.onlyForTestGetMimeTypeToBinaryTypeConvert(), mimeTypeToBinaryType);
	}
}