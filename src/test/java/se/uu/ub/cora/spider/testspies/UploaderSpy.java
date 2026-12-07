/*
 * Copyright 2022 Olov McKie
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
package se.uu.ub.cora.spider.testspies;

import java.io.InputStream;

import se.uu.ub.cora.data.DataRecord;
import se.uu.ub.cora.data.DataRecordGroup;
import se.uu.ub.cora.data.spies.DataRecordGroupSpy;
import se.uu.ub.cora.data.spies.DataRecordSpy;
import se.uu.ub.cora.spider.binary.Uploader;
import se.uu.ub.cora.testutils.mcr.MethodCallRecorder;
import se.uu.ub.cora.testutils.mrv.MethodReturnValues;

public class UploaderSpy implements Uploader {
	public MethodCallRecorder MCR = new MethodCallRecorder();
	public MethodReturnValues MRV = new MethodReturnValues();

	public UploaderSpy() {
		MCR.useMRV(MRV);
		MRV.setDefaultReturnValuesSupplier("upload", DataRecordSpy::new);
		MRV.setDefaultReturnValuesSupplier("internalUpload", DataRecordGroupSpy::new);
	}

	@Override
	public DataRecord upload(String authToken, String type, String id, InputStream inputStream,
			String resourceType) {
		return (DataRecord) MCR.addCallAndReturnFromMRV("authToken", authToken, "type", type, "id",
				id, "inputStream", inputStream, "resourceType", resourceType);
	}

	@Override
	public DataRecordGroup internalUpload(String userId, String type, String id,
			InputStream inputStream, String representation) {
		return (DataRecordGroup) MCR.addCallAndReturnFromMRV("userId", userId, "type", type, "id",
				id, "inputStream", inputStream, "representation", representation);
	}
}
